<?php
require_once 'config/conexion.php';

if (isAuthenticated()) {
    header('Location: index.php');
    exit;
}

$error = '';

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    if (!validateCSRFToken($_POST['csrf_token'] ?? '')) {
        $error = 'Token de seguridad inválido. Recarga la página.';
    } else {
        $correo   = sanitizeInput($_POST['correo']   ?? '');
        $password = $_POST['password'] ?? '';

        if (empty($correo) || empty($password)) {
            $error = 'Completa todos los campos.';
        } elseif (!isValidEmail($correo)) {
            $error = 'Correo electrónico inválido.';
        } else {
            try {
                $db   = getDB();
                $stmt = $db->prepare("SELECT id, nombre, password_hash, rol, estado FROM usuarios WHERE correo_personal = :correo LIMIT 1");
                $stmt->execute([':correo' => $correo]);
                $user = $stmt->fetch();

                if ($user && password_verify($password, $user['password_hash'])) {
                    if ($user['estado'] !== 'activo') {
                        $error = 'Tu cuenta está ' . escapeHtml($user['estado']) . '. Contacta al administrador.';
                    } else {
                        session_regenerate_id(true);
                        $_SESSION['user_id']   = $user['id'];
                        $_SESSION['user_name'] = $user['nombre'];
                        $_SESSION['user_role'] = $user['rol'];

                        updateSessionActivity($user['id']);
                        logAudit($user['id'], 'LOGIN', 'usuarios', $user['id']);
                        regenerateCSRFToken();

                        header('Location: ' . ($user['rol'] === 'administrador' ? 'admin/index.php' : 'usuario/index.php'));
                        exit;
                    }
                } else {
                    $error = 'Correo o contraseña incorrectos.';
                }
            } catch (PDOException $e) {
                error_log($e->getMessage());
                $error = 'Error del servidor. Intente más tarde.';
            }
        }
    }
}

$csrf = generateCSRFToken();
?>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Iniciar Sesión — Mundo Digital Streaming</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet">
    <link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.0/font/bootstrap-icons.css" rel="stylesheet">
    <link href="assets/css/style.css" rel="stylesheet">
</head>
<body class="login-bg">
<div class="container">
    <div class="row justify-content-center align-items-center min-vh-100">
        <div class="col-sm-10 col-md-6 col-lg-4">
            <div class="card shadow-lg border-0">
                <div class="card-body p-5">
                    <div class="text-center mb-4">
                        <i class="bi bi-play-circle-fill display-4 text-primary"></i>
                        <h3 class="fw-bold mt-2 mb-0">Mundo Digital</h3>
                        <p class="text-muted small">Streaming</p>
                    </div>

                    <?php if ($error): ?>
                    <div class="alert alert-danger alert-dismissible fade show py-2" role="alert">
                        <i class="bi bi-exclamation-triangle me-1"></i><?= $error ?>
                        <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
                    </div>
                    <?php endif; ?>

                    <form method="POST" action="login.php" novalidate>
                        <input type="hidden" name="csrf_token" value="<?= escapeHtml($csrf) ?>">

                        <div class="mb-3">
                            <label for="correo" class="form-label fw-semibold">Correo electrónico</label>
                            <input type="email" class="form-control" id="correo" name="correo"
                                   value="<?= escapeHtml(sanitizeInput($_POST['correo'] ?? '')) ?>"
                                   placeholder="tu@correo.com" required autofocus>
                        </div>

                        <div class="mb-4">
                            <label for="password" class="form-label fw-semibold">Contraseña</label>
                            <input type="password" class="form-control" id="password" name="password"
                                   placeholder="••••••••" required>
                        </div>

                        <button type="submit" class="btn btn-primary w-100 py-2 fw-semibold">
                            <i class="bi bi-box-arrow-in-right me-1"></i>Iniciar Sesión
                        </button>
                    </form>
                </div>
            </div>
        </div>
    </div>
</div>
<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js"></script>
</body>
</html>
