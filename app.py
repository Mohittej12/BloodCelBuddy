from flask import Flask, request, jsonify, send_file
from flask_cors import CORS
import random
import cv2
import numpy as np
import os
import bcrypt
import mysql.connector
import uuid
import traceback
import hashlib
import smtplib
import time
import re
from email.mime.text import MIMEText
from email.mime.multipart import MIMEMultipart
from werkzeug.utils import secure_filename

# ---------------------------
# SMTP Email Configuration
# ---------------------------
# Configure these settings for your email provider
# For Gmail: Enable "Less secure app access" or use App Password
# For college server: Get SMTP details from your IT department

SMTP_CONFIG = {
    "server": "smtp.gmail.com",
    "port": 587,
    "use_tls": True,
    "email": "mohittejgowraa@gmail.com",
    "password": "rocidfegthkdxdoc",
    "sender_name": "BloodCelBuddy"
}

# ---------------------------
# OTP Storage (In-Memory with Expiration)
# ---------------------------
# In production, consider using Redis or database storage
otp_storage = {}  # Format: {email: {"otp": "123456", "expires": timestamp, "attempts": 0}}
OTP_EXPIRY_SECONDS = 300  # OTP valid for 5 minutes
MAX_OTP_ATTEMPTS = 3      # Maximum verification attempts

# Application constants
IMG_SIZE = (64, 64)
# UPLOAD_DIR removed - no longer creating uploads directory
# UPLOAD_DIR = "uploads"
# os.makedirs(UPLOAD_DIR, exist_ok=True)

# Canonical class order used across server-side code (frontend should match)
wbc_classes = ["Basophil", "Monocyte", "Eosinophil", "Lymphocyte", "Neutrophil"]

# ---------------------------
# Offline Login Support - Credential Caching
# ---------------------------
# This dict stores hashed credentials on server for offline validation
# In production, consider using a separate cache or Redis
offline_credentials_cache = {}  # Format: {email: {"hashed_password": "...", "last_sync": timestamp}}

SIZE_THRESHOLDS = {
    "Lymphocyte": (350, 3500),
    "Neutrophil": (500, 5500),
    "Eosinophil": (2800, 4000),
    "Basophil": (2500, 3500),
    "Monocyte": (5000, 10000)
}


def generate_testing_id():
    """Generate an integer testing id suitable for INT DB columns."""
    return random.randint(10000000, 99999999)


def parse_testing_id(value):
    try:
        if isinstance(value, int):
            return value
        if isinstance(value, str):
            digits = ''.join(filter(str.isdigit, value))
            if digits:
                return int(digits)
            return generate_testing_id()
        return int(value)
    except Exception:
        return generate_testing_id()


def safe_save_filename(testing_id, filename):
    name = secure_filename(filename)
    return f"{testing_id}_{name}"

# --- Lightweight model endpoints (previously in model_sync.py) ---
from flask import Blueprint
model_bp = Blueprint("model_sync", __name__)


@model_bp.route("/model_info", methods=["GET"])
def model_info():
    # Inform clients that models are now provided by frontend
    return jsonify({
        "message": "No server-side model is hosted. Models are provided by the frontend.",
        "filename": None,
        "hash": None,
        "size_bytes": 0
    })


@model_bp.route("/model.tflite", methods=["GET"])
def download_model():
    return jsonify({"error": "Model endpoints deprecated. Obtain model from frontend."}), 410

# (blueprint will be registered after app creation)

# ---------------------------
app = Flask(__name__)
CORS(app)

# register merged blueprint (app exists now)
app.register_blueprint(model_bp)

# ---------------------------
# Database connection
try:
    db = mysql.connector.connect(
        host="localhost",
        user="root",
        password="",
        database="wbc_app"
    )
    cursor = db.cursor(buffered=True)
except Exception as e:
    print("❌ Database connection failed:", e)
    db, cursor = None, None

# ---------------------------
# Note: server no longer loads server-side model files. Frontend holds the
# trained model and must perform classification. The lightweight model
# endpoints above report this state to clients.

# ---------------------------
# parse_testing_id and generate_testing_id moved to wbc_common

def iou(boxA, boxB):
    xA = max(boxA[0], boxB[0])
    yA = max(boxA[1], boxB[1])
    xB = min(boxA[0]+boxA[2], boxB[0]+boxB[2])
    yB = min(boxA[1]+boxA[3], boxB[1]+boxB[3])
    interW = max(0, xB - xA)
    interH = max(0, yB - yA)
    interArea = interW * interH
    union = boxA[2]*boxA[3] + boxB[2]*boxB[3] - interArea
    return interArea / union if union != 0 else 0

def non_max_suppression(boxes, scores, iou_thresh=0.10):
    idxs = np.argsort(scores)[::-1]
    keep = []
    while len(idxs) > 0:
        current = idxs[0]
        keep.append(current)
        remaining = []
        for i in idxs[1:]:
            if iou(boxes[current], boxes[i]) <= iou_thresh:
                remaining.append(i)
        idxs = np.array(remaining)
    return keep

def detect_wbc_regions(img):
    hsv = cv2.cvtColor(img, cv2.COLOR_BGR2HSV)
    lower_violet = np.array([120, 50, 50])
    upper_violet = np.array([160, 255, 255])
    mask = cv2.inRange(hsv, lower_violet, upper_violet)

    kernel = np.ones((5,5), np.uint8)
    mask = cv2.morphologyEx(mask, cv2.MORPH_OPEN, kernel)
    mask = cv2.morphologyEx(mask, cv2.MORPH_CLOSE, kernel)

    contours, _ = cv2.findContours(mask, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_SIMPLE)
    boxes = []
    for cnt in contours:
        x, y, w, h = cv2.boundingRect(cnt)
        area = w*h
        if w < 20 or h < 20 or area < 500:
            continue
        roi = img[y:y+h, x:x+w]
        boxes.append({"bbox": (x, y, w, h), "roi": roi, "area": area})
    raw_boxes = [b["bbox"] for b in boxes]
    scores = [b["area"] for b in boxes]
    keep_idxs = non_max_suppression(raw_boxes, scores)
    kept = [boxes[i] for i in keep_idxs]
    return kept

def classify_wbcs(img):
    """Detect candidate WBC regions and return ROI JPEG bytes and area.

    Classification is performed by the frontend. This function only
    detects ROIs, resizes them to IMG_SIZE and returns JPEG bytes.
    """
    boxes = detect_wbc_regions(img)
    if len(boxes) == 0:
        return [], 0

    rois = []
    for b in boxes:
        roi_resized = cv2.resize(b["roi"], IMG_SIZE)
        # encode each ROI as JPEG bytes to send to frontend for classification
        _, jpeg = cv2.imencode('.jpg', roi_resized)
        rois.append({
            "bbox": b["bbox"],
            "area": b["area"],
            "jpeg_bytes": jpeg.tobytes()
        })
    return rois, len(rois)

# ---------------------------
@app.route("/analyze", methods=["POST"])
def analyze():
    try:
        raw_id = request.form.get("testing_id")
        testing_id = parse_testing_id(raw_id) if raw_id else generate_testing_id()

        if "images" not in request.files:
            return jsonify({"success": False, "message": "No images provided"}), 400

        files = request.files.getlist("images")
        overall_counts = {cls: 0 for cls in wbc_classes}
        total_wbc = 0

        for file in files:
            # Read image file directly into memory
            file_data = file.read()
            filename = secure_filename(file.filename)
            
            # Convert file data to numpy array for processing
            nparr = np.frombuffer(file_data, np.uint8)
            img = cv2.imdecode(nparr, cv2.IMREAD_COLOR)
            
            if img is None:
                continue
                
            rois, total = classify_wbcs(img)

            # Save original image into DB if cursor exists
            if cursor:
                image_id = str(uuid.uuid4())
                cursor.execute("""
                    INSERT INTO image_data (id, testing_id, image_data, filename)
                    VALUES (%s, %s, %s, %s)
                """, (image_id, testing_id, file_data, filename))
                db.commit()

            # Save ROIs as files for frontend classification / debugging
            # DISABLED: No longer saving to uploads directory
            # for i, r in enumerate(rois):
            #     try:
            #         base_name = os.path.splitext(filename)[0]
            #         safe_name = safe_save_filename(testing_id, f"{base_name}_roi{i}.jpg")
            #         out_path = os.path.join(UPLOAD_DIR, safe_name)
            #         with open(out_path, "wb") as outf:
            #             outf.write(r["jpeg_bytes"])
            #     except Exception:
            #         pass

            total_wbc += total
            
            # Save image data to database if cursor exists
            if cursor:
                image_id = str(uuid.uuid4())
                cursor.execute("""
                    INSERT INTO image_data (id, testing_id, image_data, filename)
                    VALUES (%s, %s, %s, %s)
                """, (image_id, testing_id, file_data, filename))
                db.commit()

        # Note: server no longer computes class-level counts. Frontend should
        # classify the ROI images and POST final counts to /save_analysis.

        return jsonify({
            "success": True,
            "testing_id": f"TID-{testing_id}",
            "overall_total_wbc": total_wbc,
            "overall_counts": overall_counts
        })
    except Exception as e:
        traceback.print_exc()
        return jsonify({"success": False, "message": str(e)}), 500

@app.route("/save_analysis", methods=["POST"])
def save_analysis():
    try:
        data = request.get_json(silent=True) or request.form.to_dict()
        if not data:
            return jsonify({"message": "No data provided"}), 400

        raw_id = data.get("testing_id")
        testing_id = parse_testing_id(raw_id)

        email = data.get("email", "unknown")

        def to_int(v): 
            try: return int(v)
            except: return 0

        n = to_int(data.get("neutrophils"))
        m = to_int(data.get("monocytes"))
        e = to_int(data.get("eosinophils"))
        b = to_int(data.get("basophils"))
        l = to_int(data.get("lymphocytes"))

        cursor.execute("SELECT testing_id FROM analysis WHERE testing_id=%s", (testing_id,))
        if cursor.fetchone():
            cursor.execute("""
                UPDATE analysis SET neutrophils=%s, monocytes=%s, eosinophils=%s,
                basophils=%s, lymphocytes=%s, timestamp=NOW() WHERE testing_id=%s
            """, (n, m, e, b, l, testing_id))
            msg = "Analysis updated successfully!"
        else:
            cursor.execute("""
                INSERT INTO analysis (testing_id, email, neutrophils, monocytes, eosinophils, basophils, lymphocytes)
                VALUES (%s,%s,%s,%s,%s,%s,%s)
            """, (testing_id, email, n, m, e, b, l))
            msg = "Analysis saved successfully!"

        db.commit()
        return jsonify({"message": msg, "testing_id": f"TID-{testing_id}"})
    except Exception as e:
        traceback.print_exc()
        return jsonify({"message": f"Failed to save analysis: {e}"}), 400

# ---------------------------
@app.route("/register", methods=["POST"])
def register():
    try:
        data = request.json
        email = data["email"]
        password = data["password"].encode("utf-8")
    except Exception as e:
        return jsonify({"message":"Invalid request body", "error": str(e)}), 400

    hashed = bcrypt.hashpw(password, bcrypt.gensalt()).decode("utf-8")
    try:
        if not cursor:
            return jsonify({"message":"DB not connected"}), 500
        cursor.execute("INSERT INTO users (email, password) VALUES (%s,%s)", (email, hashed))
        db.commit()
        
        # Cache credentials for offline login support
        offline_credentials_cache[email] = {
            "hashed_password": hashed,
            "last_sync": time.time()
        }
        
        return jsonify({
            "message":"User registered successfully!",
            "offline_enabled": True,
            "cache_for_offline": hashed
        })
    except Exception as err:
        return jsonify({"message":f"Registration failed: {err}"}), 400

@app.route("/login", methods=["POST"])
def login():
    try:
        data = request.json
        email = data["email"]
        password = data["password"].encode("utf-8")
        is_offline = data.get("offline_mode", False)  # Client indicates offline attempt
    except Exception as e:
        return jsonify({"message":"Invalid request body", "error": str(e)}), 400

    # OFFLINE LOGIN MODE - Use cached credentials
    if is_offline:
        if email in offline_credentials_cache:
            cached_data = offline_credentials_cache[email]
            stored_bytes = cached_data["hashed_password"]
            if isinstance(stored_bytes, str):
                stored_bytes = stored_bytes.encode("utf-8")
            
            if bcrypt.checkpw(password, stored_bytes):
                return jsonify({
                    "message": "Offline login successful!",
                    "mode": "offline",
                    "cached": True
                })
            else:
                return jsonify({"message":"Invalid credentials"}), 401
        else:
            return jsonify({
                "message": "User not cached for offline login. Please login online first.",
                "offline_available": False
            }), 401

    # ONLINE LOGIN MODE - Verify against database
    try:
        if not cursor:
            return jsonify({"message":"DB not connected"}), 500
        cursor.execute("SELECT password FROM users WHERE email=%s", (email,))
        row = cursor.fetchone()
        if not row:
            return jsonify({"message":"Invalid credentials"}), 401
        stored = row[0]
        stored_bytes = stored if isinstance(stored, bytes) else stored.encode("utf-8")
        if bcrypt.checkpw(password, stored_bytes):
            # Cache credentials for future offline use
            offline_credentials_cache[email] = {
                "hashed_password": stored_bytes.decode("utf-8") if isinstance(stored_bytes, bytes) else stored_bytes,
                "last_sync": time.time()
            }
            
            return jsonify({
                "message":"Login successful!",
                "mode": "online",
                "offline_enabled": True,
                "cache_for_offline": stored_bytes.decode("utf-8") if isinstance(stored_bytes, bytes) else stored_bytes
            })
        else:
            return jsonify({"message":"Invalid credentials"}), 401
    except Exception as e:
        return jsonify({"message":"Login failed", "error": str(e)}), 500

@app.route("/sync_offline_cache", methods=["POST"])
def sync_offline_cache():
    """
    Endpoint to sync offline cache when user comes back online.
    Client sends updated credentials to ensure cache is in sync with server.
    """
    try:
        data = request.json
        email = data["email"]
        hashed_password = data["hashed_password"]  # Client sends the cached hash
    except Exception as e:
        return jsonify({"message":"Invalid request body", "error": str(e)}), 400

    try:
        if not cursor:
            return jsonify({"message":"DB not connected"}), 500
        
        cursor.execute("SELECT password FROM users WHERE email=%s", (email,))
        row = cursor.fetchone()
        if not row:
            return jsonify({"message":"User not found"}), 404
        
        # Update cache with latest server data
        stored = row[0]
        offline_credentials_cache[email] = {
            "hashed_password": stored if isinstance(stored, str) else stored.decode("utf-8"),
            "last_sync": time.time()
        }
        
        return jsonify({
            "message": "Cache synced successfully",
            "synced": True,
            "last_sync": time.time()
        })
    except Exception as e:
        return jsonify({"message":"Sync failed", "error": str(e)}), 500

# ---------------------------
# Forgot Password Helper Functions
# ---------------------------

def is_valid_email(email):
    """Validate email format using regex"""
    pattern = r'^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}$'
    return re.match(pattern, email) is not None


def generate_otp():
    """Generate a 6-digit OTP"""
    return str(random.randint(100000, 999999))


def cleanup_expired_otps():
    """Remove expired OTPs from storage"""
    current_time = time.time()
    expired_emails = [
        email for email, data in otp_storage.items()
        if data["expires"] < current_time
    ]
    for email in expired_emails:
        del otp_storage[email]


def send_otp_email(to_email, otp):
    """
    Send OTP email using SMTP
    Returns (success: bool, message: str)
    """
    try:
        # Create message
        msg = MIMEMultipart("alternative")
        msg["Subject"] = "BloodCelBuddy - Password Reset OTP"
        msg["From"] = f"{SMTP_CONFIG['sender_name']} <{SMTP_CONFIG['email']}>"
        msg["To"] = to_email

        # Plain text version
        text = f"""
BloodCelBuddy Password Reset

Your One-Time Password (OTP) for password reset is: {otp}

This OTP is valid for {OTP_EXPIRY_SECONDS // 60} minutes.

If you did not request this password reset, please ignore this email.

Thank you,
BloodCelBuddy Team
        """

        # HTML version
        html = f"""
        <html>
        <body style="font-family: Arial, sans-serif; background-color: #FDF7FF; padding: 20px;">
            <div style="max-width: 500px; margin: 0 auto; background: white; border-radius: 16px; padding: 30px; box-shadow: 0 4px 15px rgba(156, 39, 176, 0.1);">
                <div style="text-align: center; margin-bottom: 20px;">
                    <h1 style="color: #7B1FA2; margin: 0;">BloodCelBuddy</h1>
                    <p style="color: #9C27B0; font-size: 14px;">Password Reset Request</p>
                </div>

                <div style="text-align: center; margin: 30px 0;">
                    <p style="color: #333; font-size: 16px;">Your One-Time Password (OTP) is:</p>
                    <div style="background: linear-gradient(90deg, #9C27B0, #E040FB); color: white; font-size: 32px; font-weight: bold; padding: 15px 30px; border-radius: 12px; letter-spacing: 8px; display: inline-block;">
                        {otp}
                    </div>
                </div>

                <div style="text-align: center; margin-top: 20px;">
                    <p style="color: #666; font-size: 14px;">This OTP is valid for <strong>{OTP_EXPIRY_SECONDS // 60} minutes</strong>.</p>
                    <p style="color: #999; font-size: 12px; margin-top: 20px;">If you did not request this password reset, please ignore this email.</p>
                </div>

                <hr style="border: none; border-top: 1px solid #E1BEE7; margin: 20px 0;">

                <p style="color: #999; font-size: 11px; text-align: center;">
                    This is an automated message from BloodCelBuddy. Please do not reply to this email.
                </p>
            </div>
        </body>
        </html>
        """

        part1 = MIMEText(text, "plain")
        part2 = MIMEText(html, "html")
        msg.attach(part1)
        msg.attach(part2)

        # Connect to SMTP server and send
        if SMTP_CONFIG["use_tls"]:
            server = smtplib.SMTP(SMTP_CONFIG["server"], SMTP_CONFIG["port"])
            server.starttls()
        else:
            server = smtplib.SMTP_SSL(SMTP_CONFIG["server"], SMTP_CONFIG["port"])

        server.login(SMTP_CONFIG["email"], SMTP_CONFIG["password"])
        server.sendmail(SMTP_CONFIG["email"], to_email, msg.as_string())
        server.quit()

        return True, "OTP sent successfully"

    except smtplib.SMTPAuthenticationError:
        return False, "SMTP authentication failed. Check email credentials."
    except smtplib.SMTPConnectError:
        return False, "Could not connect to SMTP server."
    except smtplib.SMTPException as e:
        return False, f"SMTP error: {str(e)}"
    except Exception as e:
        return False, f"Failed to send email: {str(e)}"


# ---------------------------
# Forgot Password Endpoints
# ---------------------------

@app.route("/forgot_password", methods=["POST"])
def forgot_password():
    """
    Step 1: User submits email, server validates and sends OTP
    Expected JSON: {"email": "user@example.com"}
    """
    try:
        data = request.json
        if not data or "email" not in data:
            return jsonify({"success": False, "message": "Email is required"}), 400

        email = data["email"].strip().lower()

        # Validate email format
        if not is_valid_email(email):
            return jsonify({"success": False, "message": "Invalid email format"}), 400

        # Check if email exists in database
        if not cursor:
            return jsonify({"success": False, "message": "Database not connected"}), 500

        cursor.execute("SELECT email FROM users WHERE email=%s", (email,))
        row = cursor.fetchone()

        if not row:
            # For security, don't reveal if email exists or not
            # But for user experience, we'll indicate it doesn't exist
            return jsonify({
                "success": False,
                "message": "No account found with this email address"
            }), 404

        # Cleanup expired OTPs
        cleanup_expired_otps()

        # Check if there's a recent OTP request (rate limiting)
        if email in otp_storage:
            remaining_time = otp_storage[email]["expires"] - time.time()
            if remaining_time > (OTP_EXPIRY_SECONDS - 60):  # Allow resend after 1 minute
                return jsonify({
                    "success": False,
                    "message": "Please wait before requesting another OTP",
                    "retry_after": int(remaining_time - (OTP_EXPIRY_SECONDS - 60))
                }), 429

        # Generate OTP
        otp = generate_otp()

        # Send OTP email
        success, message = send_otp_email(email, otp)

        if not success:
            return jsonify({"success": False, "message": message}), 500

        # Store OTP with expiration
        otp_storage[email] = {
            "otp": otp,
            "expires": time.time() + OTP_EXPIRY_SECONDS,
            "attempts": 0
        }

        return jsonify({
            "success": True,
            "message": "OTP sent successfully to your email",
            "expires_in": OTP_EXPIRY_SECONDS
        })

    except Exception as e:
        traceback.print_exc()
        return jsonify({"success": False, "message": f"An error occurred: {str(e)}"}), 500


@app.route("/verify_otp", methods=["POST"])
def verify_otp():
    """
    Step 2: User submits OTP for verification
    Expected JSON: {"email": "user@example.com", "otp": "123456"}
    Returns a reset token on success
    """
    try:
        data = request.json
        if not data or "email" not in data or "otp" not in data:
            return jsonify({
                "success": False,
                "message": "Email and OTP are required"
            }), 400

        email = data["email"].strip().lower()
        submitted_otp = str(data["otp"]).strip()

        # Cleanup expired OTPs
        cleanup_expired_otps()

        # Check if OTP exists for this email
        if email not in otp_storage:
            return jsonify({
                "success": False,
                "message": "OTP expired or not found. Please request a new one."
            }), 400

        otp_data = otp_storage[email]

        # Check if max attempts exceeded
        if otp_data["attempts"] >= MAX_OTP_ATTEMPTS:
            del otp_storage[email]
            return jsonify({
                "success": False,
                "message": "Too many failed attempts. Please request a new OTP."
            }), 429

        # Check if OTP has expired
        if time.time() > otp_data["expires"]:
            del otp_storage[email]
            return jsonify({
                "success": False,
                "message": "OTP has expired. Please request a new one."
            }), 400

        # Verify OTP
        if submitted_otp != otp_data["otp"]:
            otp_storage[email]["attempts"] += 1
            remaining_attempts = MAX_OTP_ATTEMPTS - otp_storage[email]["attempts"]
            return jsonify({
                "success": False,
                "message": f"Invalid OTP. {remaining_attempts} attempts remaining."
            }), 400

        # OTP is valid - generate reset token
        reset_token = str(uuid.uuid4())

        # Update storage with reset token (reuse the same entry)
        otp_storage[email] = {
            "reset_token": reset_token,
            "expires": time.time() + 600,  # Token valid for 10 minutes
            "verified": True
        }

        return jsonify({
            "success": True,
            "message": "OTP verified successfully",
            "reset_token": reset_token
        })

    except Exception as e:
        traceback.print_exc()
        return jsonify({"success": False, "message": f"An error occurred: {str(e)}"}), 500


@app.route("/reset_password", methods=["POST"])
def reset_password():
    """
    Step 3: User submits new password with reset token
    Expected JSON: {"email": "user@example.com", "reset_token": "uuid", "new_password": "newpass"}
    """
    try:
        data = request.json
        if not data:
            return jsonify({"success": False, "message": "Request body is required"}), 400

        required_fields = ["email", "reset_token", "new_password"]
        for field in required_fields:
            if field not in data:
                return jsonify({
                    "success": False,
                    "message": f"{field} is required"
                }), 400

        email = data["email"].strip().lower()
        reset_token = data["reset_token"].strip()
        new_password = data["new_password"]

        # Validate password strength (same rules as registration)
        password_pattern = r'^(?=.*[0-9])(?=.*[A-Z])(?=.*[@#$%^&+=!]).{8,}$'
        if not re.match(password_pattern, new_password):
            return jsonify({
                "success": False,
                "message": "Password must be at least 8 characters with a number, uppercase letter, and special character"
            }), 400

        # Cleanup expired tokens
        cleanup_expired_otps()

        # Verify reset token
        if email not in otp_storage:
            return jsonify({
                "success": False,
                "message": "Reset session expired. Please start over."
            }), 400

        stored_data = otp_storage[email]

        if not stored_data.get("verified"):
            return jsonify({
                "success": False,
                "message": "OTP not verified. Please verify OTP first."
            }), 400

        if stored_data.get("reset_token") != reset_token:
            return jsonify({
                "success": False,
                "message": "Invalid reset token"
            }), 400

        if time.time() > stored_data["expires"]:
            del otp_storage[email]
            return jsonify({
                "success": False,
                "message": "Reset session expired. Please start over."
            }), 400

        # Update password in database
        if not cursor:
            return jsonify({"success": False, "message": "Database not connected"}), 500

        hashed = bcrypt.hashpw(new_password.encode("utf-8"), bcrypt.gensalt()).decode("utf-8")

        cursor.execute("UPDATE users SET password=%s WHERE email=%s", (hashed, email))
        db.commit()

        # Clear the reset session
        del otp_storage[email]

        return jsonify({
            "success": True,
            "message": "Password reset successfully. You can now login with your new password."
        })

    except Exception as e:
        traceback.print_exc()
        return jsonify({"success": False, "message": f"An error occurred: {str(e)}"}), 500


@app.route("/resend_otp", methods=["POST"])
def resend_otp():
    """
    Resend OTP to user's email
    Expected JSON: {"email": "user@example.com"}
    """
    try:
        data = request.json
        if not data or "email" not in data:
            return jsonify({"success": False, "message": "Email is required"}), 400

        email = data["email"].strip().lower()

        # Validate email exists
        if not cursor:
            return jsonify({"success": False, "message": "Database not connected"}), 500

        cursor.execute("SELECT email FROM users WHERE email=%s", (email,))
        row = cursor.fetchone()

        if not row:
            return jsonify({
                "success": False,
                "message": "No account found with this email address"
            }), 404

        # Check rate limiting
        if email in otp_storage:
            remaining_time = otp_storage[email].get("expires", 0) - time.time()
            if remaining_time > (OTP_EXPIRY_SECONDS - 60):
                return jsonify({
                    "success": False,
                    "message": "Please wait before requesting another OTP",
                    "retry_after": int(remaining_time - (OTP_EXPIRY_SECONDS - 60))
                }), 429

        # Generate and send new OTP
        otp = generate_otp()
        success, message = send_otp_email(email, otp)

        if not success:
            return jsonify({"success": False, "message": message}), 500

        otp_storage[email] = {
            "otp": otp,
            "expires": time.time() + OTP_EXPIRY_SECONDS,
            "attempts": 0
        }

        return jsonify({
            "success": True,
            "message": "OTP resent successfully",
            "expires_in": OTP_EXPIRY_SECONDS
        })

    except Exception as e:
        traceback.print_exc()
        return jsonify({"success": False, "message": f"An error occurred: {str(e)}"}), 500


# (model endpoints are provided by the restored model_sync.py blueprint)

# ---------------------------
if __name__ == "__main__":
    try:
        # Disable debug mode to avoid threading issues
        # Use threaded=True to handle concurrent requests safely
        app.run(
            host="0.0.0.0",
            port=5000,
            debug=False,
            threaded=True,
            use_reloader=False
        )
    except Exception as e:
        print(f"Error starting server: {e}")
        traceback.print_exc()

