<?php
require_once 'config/conexion.php';

if (isAuthenticated()) {
    logAudit($_SESSION['user_id'], 'LOGOUT', 'usuarios', $_SESSION['user_id']);
}

destroySession();
header('Location: login.php');
exit;
