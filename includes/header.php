<?php
// Expected vars: $pageTitle (string), $currentPage (string), $basePath ('' or '../')
$pageTitle   = $pageTitle   ?? 'Panel';
$currentPage = $currentPage ?? '';
$basePath    = $basePath    ?? '';

function navLink(string $href, string $icon, string $label, string $current, string $key): string {
    $active = $current === $key ? ' active' : '';
    return "<li class=\"nav-item\"><a class=\"nav-link{$active}\" href=\"{$href}\"><i class=\"bi bi-{$icon} me-1\"></i>{$label}</a></li>";
}
?>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><?= escapeHtml($pageTitle) ?> — Mundo Digital Streaming</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet">
    <link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.0/font/bootstrap-icons.css" rel="stylesheet">
    <link href="<?= $basePath ?>assets/css/style.css" rel="stylesheet">
</head>
<body>

<nav class="navbar navbar-expand-lg navbar-dark bg-primary">
    <div class="container-fluid px-4">
        <a class="navbar-brand fw-bold" href="<?= $basePath ?>index.php">
            <i class="bi bi-play-circle-fill me-2"></i>Mundo Digital
        </a>
        <button class="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#mainNav">
            <span class="navbar-toggler-icon"></span>
        </button>
        <div class="collapse navbar-collapse" id="mainNav">
            <ul class="navbar-nav me-auto">
                <?php if (isAdmin()): ?>
                    <?= navLink($basePath.'admin/index.php',       'speedometer2',       'Dashboard',    $currentPage, 'dashboard') ?>
                    <?= navLink($basePath.'admin/usuarios.php',    'people',             'Usuarios',     $currentPage, 'usuarios') ?>
                    <?= navLink($basePath.'admin/cuentas.php',     'collection-play',    'Cuentas',      $currentPage, 'cuentas') ?>
                    <?= navLink($basePath.'admin/asignaciones.php','link-45deg',         'Asignaciones', $currentPage, 'asignaciones') ?>
                <?php else: ?>
                    <?= navLink($basePath.'usuario/index.php',     'collection-play',    'Mis Cuentas',  $currentPage, 'mis-cuentas') ?>
                <?php endif; ?>
            </ul>
            <ul class="navbar-nav">
                <li class="nav-item dropdown">
                    <a class="nav-link dropdown-toggle" href="#" data-bs-toggle="dropdown">
                        <i class="bi bi-person-circle me-1"></i><?= escapeHtml($_SESSION['user_name'] ?? 'Usuario') ?>
                    </a>
                    <ul class="dropdown-menu dropdown-menu-end">
                        <li><span class="dropdown-item-text text-muted small text-capitalize"><?= escapeHtml($_SESSION['user_role'] ?? '') ?></span></li>
                        <li><hr class="dropdown-divider"></li>
                        <li>
                            <a class="dropdown-item text-danger" href="<?= $basePath ?>logout.php">
                                <i class="bi bi-box-arrow-right me-1"></i>Cerrar sesión
                            </a>
                        </li>
                    </ul>
                </li>
            </ul>
        </div>
    </div>
</nav>

<div class="container-fluid py-4 px-4">
