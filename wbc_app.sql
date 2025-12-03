-- phpMyAdmin SQL Dump
-- version 5.2.1
-- https://www.phpmyadmin.net/
--
-- Host: 127.0.0.1
-- Generation Time: Dec 01, 2025 at 06:25 PM
-- Server version: 10.4.32-MariaDB
-- PHP Version: 8.0.30

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Database: `wbc_app`
--

-- --------------------------------------------------------

--
-- Table structure for table `analysis`
--

CREATE TABLE `analysis` (
  `testing_id` int(11) NOT NULL,
  `email` varchar(255) NOT NULL,
  `neutrophils` int(11) DEFAULT 0,
  `monocytes` int(11) DEFAULT 0,
  `eosinophils` int(11) DEFAULT 0,
  `basophils` int(11) DEFAULT 0,
  `lymphocytes` int(11) DEFAULT 0,
  `timestamp` timestamp NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Dumping data for table `analysis`
--

INSERT INTO `analysis` (`testing_id`, `email`, `neutrophils`, `monocytes`, `eosinophils`, `basophils`, `lymphocytes`, `timestamp`) VALUES
(1, 'gowra@gmail.com', 1, 1, 1, 1, 1, '2025-10-24 17:15:30'),
(9, 'mohit@gmail.com', 1, 0, 1, 0, 1, '2025-11-10 05:45:42'),
(36, 'unknown', 11, 2, 5, 1, 82, '2025-11-30 06:05:55'),
(57, 'mohittejg@gmail.com', 0, 0, 0, 0, 0, '2025-12-01 12:22:51'),
(67, 'mohittejg@gmail.com', 1, 0, 1, 0, 1, '2025-11-30 08:37:07'),
(85, 'unknown', 16, 3, 8, 3, 71, '2025-10-30 07:28:10'),
(96, 'unknown', 16, 3, 7, 2, 71, '2025-11-09 18:09:14'),
(152, 'unknown', 16, 3, 7, 2, 71, '2025-11-04 13:03:17'),
(177, 'unknown', 14, 2, 6, 2, 76, '2025-11-06 05:39:47'),
(178, 'unknown', 13, 2, 5, 1, 79, '2025-11-30 08:24:34'),
(209, 'unknown', 13, 2, 5, 1, 79, '2025-11-30 08:16:56'),
(374, 'gowra@gmail.com', 1, 0, 1, 0, 1, '2025-10-24 17:54:09'),
(401, 'unknown', 12, 2, 5, 1, 81, '2025-11-09 17:45:47'),
(420, 'me@gmail.com', 1, 0, 1, 0, 1, '2025-11-12 04:03:37'),
(454, 'mohittejg@gmail.com', 1, 0, 0, 0, 0, '2025-11-29 17:12:38'),
(532, 'unknown', 14, 2, 6, 2, 76, '2025-11-04 13:12:38'),
(579, 'unknown', 9, 1, 4, 1, 85, '2025-10-30 07:40:01'),
(660, 'unknown', 84, 0, 1, 1, 14, '2025-11-29 17:24:28'),
(706, 'unknown', 20, 20, 21, 18, 21, '2025-11-05 04:30:08'),
(890, 'unknown', 16, 3, 7, 2, 71, '2025-11-09 18:01:22'),
(935, 'unknown', 6, 0, 1, 0, 92, '2025-12-01 11:54:14'),
(967, 'unknown', 15, 2, 6, 2, 74, '2025-11-26 18:50:25'),
(1043, 'unknown', 20, 20, 21, 18, 21, '2025-11-05 10:33:52'),
(1060, 'unknown', 18, 4, 8, 4, 66, '2025-11-30 06:12:48'),
(1263, 'unknown', 14, 2, 6, 2, 76, '2025-11-04 13:10:13'),
(1287, 'ai_user', 2, 0, 4, 0, 6, '2025-10-29 13:56:55'),
(1736, 'unknown', 20, 20, 21, 18, 21, '2025-11-05 10:33:24'),
(2249, 'unknown', 18, 4, 9, 4, 65, '2025-11-12 04:04:53'),
(2820, 'ai_user', 9, 0, 0, 1, 19, '2025-10-24 18:00:59'),
(3464, 'unknown', 20, 20, 21, 18, 21, '2025-11-05 09:20:42'),
(4263, 'unknown', 13, 2, 5, 1, 79, '2025-11-09 18:13:42'),
(4523, 'unknown', 2, 6, 75, 15, 2, '2025-11-05 05:58:01'),
(4620, 'unknown', 18, 4, 8, 3, 66, '2025-11-03 05:42:50'),
(4903, 'gowra@gmail.com', 1, 0, 0, 0, 1, '2025-10-24 17:59:24'),
(5114, 'mohit@gmail.com', 1, 0, 0, 1, 0, '2025-11-10 07:56:07'),
(5271, 'unknown', 16, 3, 7, 2, 71, '2025-11-09 17:57:30'),
(5525, 'unknown', 15, 2, 6, 2, 75, '2025-11-05 13:04:14'),
(5553, 'mohittejg@gmail.com', 0, 0, 0, 0, 0, '2025-11-30 08:38:46'),
(6083, 'ai_user', 0, 0, 0, 0, 29, '2025-10-24 17:59:50'),
(6137, 'unknown', 20, 20, 21, 18, 21, '2025-11-05 10:33:04'),
(6363, 'unknown', 15, 2, 6, 2, 74, '2025-11-03 05:32:03'),
(6862, 'mohittejg@gmail.com', 1, 0, 0, 0, 1, '2025-12-01 12:51:00'),
(7091, 'unknown', 12, 1, 4, 1, 81, '2025-11-05 13:05:32'),
(8077, 'unknown', 18, 4, 9, 4, 65, '2025-11-10 07:54:22'),
(8139, 'unknown', 18, 4, 8, 3, 66, '2025-11-03 05:41:23'),
(8154, 'unknown', 13, 2, 5, 1, 79, '2025-11-30 05:54:01'),
(8229, 'unknown', 12, 2, 5, 1, 81, '2025-11-04 13:15:50'),
(8238, 'mohith@gmail.com', 1, 0, 0, 0, 1, '2025-11-03 05:18:10'),
(8293, 'unknown', 15, 3, 7, 2, 73, '2025-11-05 09:11:47'),
(8324, 'unknown', 3, 8, 71, 16, 3, '2025-11-05 05:57:41'),
(8642, 'unknown', 20, 20, 21, 18, 21, '2025-11-05 09:20:07'),
(8849, 'unknown', 12, 2, 5, 1, 81, '2025-11-09 17:57:59'),
(9097, 'unknown', 20, 20, 21, 18, 21, '2025-11-05 03:55:52'),
(9920, 'unknown', 12, 2, 5, 1, 81, '2025-11-09 18:08:35'),
(11975, 'unknown', 15, 2, 6, 2, 74, '2025-11-29 17:32:12'),
(15928, 'unknown', 14, 2, 6, 2, 76, '2025-11-04 13:01:31'),
(18073, 'unknown', 18, 4, 8, 3, 66, '2025-11-03 05:21:25'),
(23962, 'unknown', 16, 3, 7, 2, 71, '2025-11-04 13:07:42'),
(26384, 'unknown', 9, 1, 4, 1, 85, '2025-10-30 07:39:38'),
(26485, 'unknown', 12, 2, 5, 1, 80, '2025-11-10 07:47:35'),
(30391, 'kosurumohan04@gmail.com', 1, 0, 0, 0, 0, '2025-12-01 11:53:41'),
(36060, 'unknown', 9, 1, 4, 1, 85, '2025-10-30 07:30:20'),
(39648, 'unknown', 13, 2, 5, 2, 78, '2025-11-05 13:01:52'),
(40693, 'unknown', 12, 2, 5, 1, 81, '2025-10-30 05:54:57'),
(45384, 'mohittejg@gmail.com', 0, 0, 0, 0, 0, '2025-12-01 12:18:33'),
(46089, 'unknown', 13, 2, 5, 1, 79, '2025-10-30 05:53:56'),
(50830, 'unknown', 18, 4, 9, 4, 65, '2025-11-10 07:55:33'),
(56376, 'unknown', 18, 4, 9, 4, 65, '2025-11-12 04:04:05'),
(57334, 'unknown', 12, 2, 5, 1, 80, '2025-11-10 07:54:48'),
(61608, 'unknown', 15, 2, 6, 2, 74, '2025-11-09 18:03:27'),
(63811, 'unknown', 12, 2, 5, 1, 80, '2025-11-10 08:20:02'),
(68630, 'unknown', 12, 1, 4, 1, 81, '2025-11-06 05:39:14'),
(68757, 'unknown', 14, 2, 6, 2, 76, '2025-11-04 13:09:47'),
(69831, 'unknown', 12, 2, 5, 1, 81, '2025-12-01 12:41:21'),
(70709, 'xyz@gmail.com', 1, 0, 0, 0, 1, '2025-11-26 18:49:05'),
(72376, 'mohittejg@gmail.com', 1, 0, 1, 0, 0, '2025-12-01 12:40:51'),
(72483, '100@gmail.com', 1, 0, 1, 0, 1, '2025-10-29 13:54:51'),
(78138, 'unknown', 20, 20, 21, 18, 21, '2025-11-05 10:24:56'),
(80098, 'unknown', 20, 20, 21, 18, 21, '2025-11-05 03:39:25'),
(82366, 'unknown', 20, 20, 21, 18, 21, '2025-11-05 03:38:17'),
(82891, 'unknown', 11, 2, 5, 1, 82, '2025-11-29 17:41:31'),
(83914, 'unknown', 20, 20, 21, 18, 21, '2025-11-05 10:25:17'),
(84904, 'unknown', 16, 4, 8, 3, 69, '2025-10-30 07:42:41'),
(90913, 'unknown', 13, 2, 5, 1, 79, '2025-12-01 16:58:19'),
(95035, 'unknown', 18, 4, 8, 3, 66, '2025-11-03 05:43:42'),
(95860, 'unknown', 20, 20, 21, 18, 21, '2025-11-05 03:50:26'),
(99199, 'unknown', 13, 2, 6, 1, 77, '2025-11-05 13:03:11'),
(99445, 'unknown', 19, 5, 10, 4, 62, '2025-11-10 05:46:21'),
(166252, 'unknown', 13, 2, 5, 1, 79, '2025-11-09 18:07:50'),
(174305, 'unknown', 20, 20, 21, 18, 21, '2025-11-05 03:34:33'),
(182666, 'unknown', 15, 3, 7, 2, 73, '2025-11-05 09:11:11'),
(190968, 'unknown', 13, 2, 5, 1, 79, '2025-10-30 05:54:37'),
(278955, 'unknown', 20, 20, 21, 18, 21, '2025-11-05 09:21:53'),
(289929, 'unknown', 13, 2, 5, 1, 79, '2025-11-29 17:44:59'),
(294576, 'unknown', 18, 21, 21, 20, 20, '2025-11-05 05:45:04'),
(303634, 'unknown', 18, 4, 9, 4, 65, '2025-11-10 07:55:11'),
(321731, 'unknown', 12, 3, 7, 2, 77, '2025-11-29 17:13:47'),
(325892, 'unknown', 20, 20, 21, 18, 21, '2025-11-05 10:26:59'),
(344796, 'unknown', 12, 2, 5, 1, 81, '2025-12-01 16:59:17'),
(375366, 'unknown', 16, 4, 8, 3, 69, '2025-10-30 07:41:38'),
(390970, 'unknown', 20, 20, 21, 18, 21, '2025-11-05 09:00:29'),
(416262, 'unknown', 12, 2, 5, 1, 80, '2025-11-09 17:58:27'),
(464365, 'unknown', 16, 4, 8, 3, 69, '2025-11-05 04:43:18'),
(481286, 'unknown', 19, 5, 10, 4, 62, '2025-11-04 08:52:15'),
(554286, 'unknown', 16, 3, 7, 2, 71, '2025-12-01 12:16:20'),
(595490, 'unknown', 20, 20, 21, 18, 21, '2025-11-05 09:19:44'),
(639381, 'unknown', 16, 3, 7, 2, 71, '2025-11-29 17:28:24'),
(664637, 'unknown', 17, 4, 9, 3, 66, '2025-11-10 07:50:25'),
(686872, 'prudhvi@gmail.com', 1, 0, 1, 0, 1, '2025-11-04 12:58:44'),
(720350, 'unknown', 15, 2, 6, 2, 74, '2025-11-09 18:08:14'),
(722179, 'unknown', 12, 2, 5, 1, 81, '2025-11-09 18:03:55'),
(764687, 'harsha@gmail.com', 1, 0, 1, 1, 1, '2025-11-03 05:40:52'),
(835924, 'unknown', 13, 2, 5, 1, 79, '2025-11-09 18:08:54'),
(894658, 'unknown', 15, 2, 6, 2, 74, '2025-11-29 17:30:22'),
(979211, 'mohankosuru1807@gmail.com', 1, 0, 1, 0, 1, '2025-10-30 05:52:40'),
(996861, 'unknown', 20, 20, 21, 18, 21, '2025-11-05 04:00:37'),
(1660394, 'ak@gmail.com', 1, 0, 0, 0, 0, '2025-11-04 08:50:37'),
(1727808, 'unknown', 94, 0, 0, 0, 6, '2025-11-29 17:15:32'),
(4210144, 'unknown', 13, 2, 5, 1, 79, '2025-11-26 18:49:56'),
(4766379, 'unknown', 1, 6, 77, 13, 2, '2025-11-05 07:35:28'),
(7339645, 'unknown', 16, 3, 7, 2, 71, '2025-11-04 13:05:01'),
(7345675, 'unknown', 20, 20, 21, 18, 21, '2025-11-05 10:26:42'),
(7547342, 'unknown', 12, 2, 5, 1, 81, '2025-11-09 17:46:21'),
(7733476, 'unknown', 16, 3, 7, 2, 71, '2025-11-09 18:04:19'),
(8888391, 'mohit@gmail.com', 1, 0, 0, 1, 0, '2025-10-30 05:12:50'),
(8952435, 'mohittejg@gmail.com', 0, 0, 0, 0, 0, '2025-12-01 12:40:42'),
(9525928, 'unknown', 18, 5, 9, 4, 64, '2025-11-05 13:07:07'),
(9753569, 'unknown', 3, 8, 70, 16, 4, '2025-11-05 05:57:22'),
(61474679, 'unknown', 13, 2, 5, 1, 79, '2025-11-29 17:29:56'),
(61775821, 'unknown', 18, 4, 9, 4, 65, '2025-11-12 03:41:26'),
(85334906, 'unknown', 16, 3, 7, 2, 71, '2025-11-26 18:50:58'),
(2147483647, 'ai_user', 1, 0, 0, 0, 79, '2025-10-24 17:17:31');

-- --------------------------------------------------------

--
-- Table structure for table `users`
--

CREATE TABLE `users` (
  `id` int(11) NOT NULL,
  `email` varchar(255) NOT NULL,
  `password` varchar(255) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Dumping data for table `users`
--

INSERT INTO `users` (`id`, `email`, `password`) VALUES
(1, 'gowra@gmail.com', '$2b$12$/dUSEvKbLLbyjtBq/1qhz.ulsxl9Z2zRtsOw6VBZZkTpSklchZu46'),
(2, '100@gmail.com', '$2b$12$QMcjIwYEHLD222p57sRqw.xgeOfTQ4paPvOGYMDLK7HzLrB0CHWN.'),
(5, 'mohit@gmail.com', '$2b$12$/uR3kEYntMzUw9CpRKXaOO3qawq0s3kgyWmA0MEbvrOGTPeh6xLxm'),
(6, 'mohankosuru1807@gmail.com', '$2b$12$AQxB/k.xP1KwheMcuBvDZuEsZvZcsrIrL2r.hQ3vgeJ.ywx5Fno1S'),
(17, 'mohith@gmail.com', '$2b$12$HyIXQzKAQEu03hJ36WBZLeANXh9v8tWUc83Y9FLwouOZQsNqSsAO2'),
(18, 'chan@gmail.com', '$2b$12$DSCBncCfSVXig2xzbCWY8O0c9SMcEzKzffL.pI2HaJ9buLGyF56JS'),
(19, 'harsha@gmail.com', '$2b$12$Q7bA4jFWW/k3sHqBYtLry.f4mTH4SFN6FKv7BZLzIBulfvbFG2vca'),
(20, 'ak@gmail.com', '$2b$12$ILsGHnJcxx1MO6xwZN2sMuLYEZZIK1LhqT5bKzh0IuQiFLkvEwt2C'),
(21, 'prudhvi@gmail.com', '$2b$12$XUpAqE/Vlg1xG1/s8AKV/eMKzr/Pan/NaOK6n7IlAlSWpoVpzMZYm'),
(22, 'tej@gmail.com', '$2b$12$PyPRDf7NeLTYnRH5b0PyLOPUSDt0arkQ0Hv13fa/GWNWCARBhder2'),
(23, 'me@gmail.com', '$2b$12$.yVhPYUCdnJahNEDjIWmdOJdEjJugcBLGCitOoE3ClCMNzEzHSIKG'),
(24, 'xyz@gmail.com', '$2b$12$oQnDZwhS3FFPOof46yyrYOZh/6vxMJYEuRBqZ9N4HLjZBNCtcUEni'),
(25, 'mohittejg@gmail.com', '$2b$12$wyuyIMOzWq02Fp9/qD/3Huza9Yzg0IifVGd.7WtMxH4EqN.LzrVra'),
(27, 'kosurumohan04@gmail.com', '$2b$12$etwu3rVcWOXWkNqkSf8YAe3ymh77/dOs0xDwqenHhRDJafCnuvT.e');

--
-- Indexes for dumped tables
--

--
-- Indexes for table `analysis`
--
ALTER TABLE `analysis`
  ADD PRIMARY KEY (`testing_id`);

--
-- Indexes for table `users`
--
ALTER TABLE `users`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `email` (`email`);

--
-- AUTO_INCREMENT for dumped tables
--

--
-- AUTO_INCREMENT for table `analysis`
--
ALTER TABLE `analysis`
  MODIFY `testing_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=2147483648;

--
-- AUTO_INCREMENT for table `users`
--
ALTER TABLE `users`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=28;
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
