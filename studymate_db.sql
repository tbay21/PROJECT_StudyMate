-- phpMyAdmin SQL Dump
-- version 5.2.1
-- https://www.phpmyadmin.net/
--
-- Host: 127.0.0.1
-- Waktu pembuatan: 11 Des 2026 pada 13.00
-- Versi server: 10.4.32-MariaDB
-- Versi PHP: 8.2.12

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Database: `studymate_db`
--

-- --------------------------------------------------------

--
-- Struktur dari tabel `sesi_belajar`
--

CREATE TABLE `sesi_belajar` (
  `id_sesi` int(11) NOT NULL,
  `mata_kuliah` varchar(100) NOT NULL,
  `topik` varchar(150) NOT NULL,
  `jenis_sesi` enum('TEORI','PRAKTIKUM','REVIEW_UJIAN') NOT NULL,
  `tanggal_jadwal` date NOT NULL,
  `durasi_menit` int(11) NOT NULL,
  `catatan_khusus` varchar(150) DEFAULT '',
  `status` enum('BELUM','SELESAI') NOT NULL DEFAULT 'BELUM'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Indexes for dumped tables
--

--
-- Indeks untuk tabel `sesi_belajar`
--
ALTER TABLE `sesi_belajar`
  ADD PRIMARY KEY (`id_sesi`);

--
-- AUTO_INCREMENT untuk tabel yang dibuang
--

--
-- AUTO_INCREMENT untuk tabel `sesi_belajar`
--
ALTER TABLE `sesi_belajar`
  MODIFY `id_sesi` int(11) NOT NULL AUTO_INCREMENT;
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
