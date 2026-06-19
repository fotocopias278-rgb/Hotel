<?php
require_once 'config/conexion.php';

if (isAuthenticated()) {
    header('Location: ' . (isAdmin() ? 'admin/index.php' : 'usuario/index.php'));
} else {
    header('Location: login.php');
}
exit;
