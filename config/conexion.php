<?php
/**
 * MUNDO DIGITAL STREAMING - CONFIGURACIÓN DE BASE DE DATOS
 * Conexión segura mediante PDO con sentencias preparadas
 * Compatible con PHP 7.4+ y 8.x / MySQL 8.0+
 */

// Configuración de la base de datos
define('DB_HOST', 'localhost');
define('DB_PORT', '3306');
define('DB_NAME', 'mundo_digital_streaming');
define('DB_USER', 'tu_usuario_db');
define('DB_PASS', 'tu_password_db');
define('DB_CHARSET', 'utf8mb4');

// Configuración de sesiones
ini_set('session.cookie_httponly', 1);
ini_set('session.use_only_cookies', 1);
// En producción con HTTPS establecer en 1; en desarrollo HTTP puede ser 0
ini_set('session.cookie_secure', isset($_SERVER['HTTPS']) && $_SERVER['HTTPS'] === 'on' ? 1 : 0);
ini_set('session.gc_maxlifetime', 1800);

// Iniciar sesión de forma segura
if (session_status() === PHP_SESSION_NONE) {
    session_start();
}

/**
 * Clase de conexión a base de datos usando PDO
 * Implementa patrón Singleton para evitar múltiples conexiones
 */
class Database {
    private static $instance = null;
    private $connection;

    private function __construct() {
        try {
            $dsn = "mysql:host=" . DB_HOST . ";port=" . DB_PORT . ";dbname=" . DB_NAME . ";charset=" . DB_CHARSET;

            $options = [
                PDO::ATTR_ERRMODE            => PDO::ERRMODE_EXCEPTION,
                PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
                PDO::ATTR_EMULATE_PREPARES   => false,
                PDO::ATTR_PERSISTENT         => false,
                PDO::MYSQL_ATTR_INIT_COMMAND => "SET NAMES " . DB_CHARSET . " COLLATE utf8mb4_unicode_ci"
            ];

            $this->connection = new PDO($dsn, DB_USER, DB_PASS, $options);

        } catch (PDOException $e) {
            error_log("Error de conexión a BD: " . $e->getMessage());
            http_response_code(500);
            die(json_encode([
                'success' => false,
                'message' => 'Error de conexión al servidor. Intente más tarde.'
            ]));
        }
    }

    public static function getInstance() {
        if (self::$instance === null) {
            self::$instance = new self();
        }
        return self::$instance;
    }

    public function getConnection() {
        return $this->connection;
    }

    private function __clone() {}

    // Evita la deserialización del Singleton
    public function __wakeup() {
        throw new \Exception("No se puede deserializar un Singleton.");
    }
}

/**
 * Función auxiliar para obtener la instancia de conexión
 * @return PDO
 */
function getDB() {
    return Database::getInstance()->getConnection();
}

/**
 * Función para generar token CSRF
 * @return string
 */
function generateCSRFToken() {
    if (empty($_SESSION['csrf_token'])) {
        $_SESSION['csrf_token'] = bin2hex(random_bytes(32));
    }
    return $_SESSION['csrf_token'];
}

/**
 * Función para validar token CSRF
 * @param string $token
 * @return bool
 */
function validateCSRFToken($token) {
    if (!isset($_SESSION['csrf_token']) || empty($token)) {
        return false;
    }
    return hash_equals($_SESSION['csrf_token'], $token);
}

/**
 * Función para regenerar token CSRF
 * @return string
 */
function regenerateCSRFToken() {
    $_SESSION['csrf_token'] = bin2hex(random_bytes(32));
    return $_SESSION['csrf_token'];
}

/**
 * Función para verificar si el usuario está autenticado
 * @return bool
 */
function isAuthenticated() {
    return isset($_SESSION['user_id']) && isset($_SESSION['user_role']);
}

/**
 * Función para verificar si el usuario es administrador
 * @return bool
 */
function isAdmin() {
    return isAuthenticated() && $_SESSION['user_role'] === 'administrador';
}

/**
 * Limpia espacios y barras de una entrada de usuario.
 * No aplica htmlspecialchars aquí; usar escapeHtml() al renderizar en vistas.
 * @param string $data
 * @return string
 */
function sanitizeInput($data) {
    return trim(stripslashes($data));
}

/**
 * Escapa una cadena para salida segura en HTML.
 * Llamar siempre al imprimir datos en plantillas/vistas.
 * @param string $data
 * @return string
 */
function escapeHtml($data) {
    return htmlspecialchars($data, ENT_QUOTES, 'UTF-8');
}

/**
 * Función para validar email
 * @param string $email
 * @return bool
 */
function isValidEmail($email) {
    return filter_var($email, FILTER_VALIDATE_EMAIL) !== false;
}

/**
 * Función para validar celular (formato internacional básico)
 * @param string $celular
 * @return bool
 */
function isValidCelular($celular) {
    return (bool) preg_match('/^[0-9+\-\s()]{8,20}$/', $celular);
}

/**
 * Función para registrar log de auditoría
 * @param int|null $userId
 * @param string $accion
 * @param string|null $tablaAfectada
 * @param int|null $registroId
 * @param array|null $datosAnteriores
 * @param array|null $datosNuevos
 */
function logAudit($userId, $accion, $tablaAfectada = null, $registroId = null, $datosAnteriores = null, $datosNuevos = null) {
    try {
        $db = getDB();
        $ipAddress = $_SERVER['REMOTE_ADDR'] ?? 'unknown';

        $stmt = $db->prepare("INSERT INTO logs_auditoria (usuario_id, accion, tabla_afectada, registro_id, datos_anteriores, datos_nuevos, ip_address) VALUES (:usuario_id, :accion, :tabla_afectada, :registro_id, :datos_anteriores, :datos_nuevos, :ip_address)");

        $stmt->execute([
            ':usuario_id'       => $userId,
            ':accion'           => $accion,
            ':tabla_afectada'   => $tablaAfectada,
            ':registro_id'      => $registroId,
            ':datos_anteriores' => $datosAnteriores ? json_encode($datosAnteriores, JSON_UNESCAPED_UNICODE) : null,
            ':datos_nuevos'     => $datosNuevos ? json_encode($datosNuevos, JSON_UNESCAPED_UNICODE) : null,
            ':ip_address'       => $ipAddress
        ]);
    } catch (PDOException $e) {
        error_log("Error en log de auditoría: " . $e->getMessage());
    }
}

/**
 * Función para actualizar última actividad de sesión
 * @param int $userId
 */
function updateSessionActivity($userId) {
    try {
        $db = getDB();
        $ipAddress = $_SERVER['REMOTE_ADDR'] ?? 'unknown';
        $userAgent = $_SERVER['HTTP_USER_AGENT'] ?? 'unknown';

        if (isset($_SESSION['session_token'])) {
            $stmt = $db->prepare("UPDATE sesiones_activas SET ultima_actividad = CURRENT_TIMESTAMP WHERE usuario_id = :usuario_id AND token_sesion = :token_sesion");
            $stmt->execute([
                ':usuario_id'   => $userId,
                ':token_sesion' => $_SESSION['session_token']
            ]);
        } else {
            $tokenSesion = bin2hex(random_bytes(64));
            $_SESSION['session_token'] = $tokenSesion;

            $stmt = $db->prepare("INSERT INTO sesiones_activas (usuario_id, token_sesion, ip_address, user_agent) VALUES (:usuario_id, :token_sesion, :ip_address, :user_agent)");
            $stmt->execute([
                ':usuario_id'   => $userId,
                ':token_sesion' => $tokenSesion,
                ':ip_address'   => $ipAddress,
                ':user_agent'   => $userAgent
            ]);
        }
    } catch (PDOException $e) {
        error_log("Error actualizando actividad de sesión: " . $e->getMessage());
    }
}

/**
 * Función para cerrar sesión correctamente
 */
function destroySession() {
    if (isset($_SESSION['user_id']) && isset($_SESSION['session_token'])) {
        try {
            $db = getDB();
            $stmt = $db->prepare("UPDATE sesiones_activas SET estado = 'cerrada' WHERE usuario_id = :usuario_id AND token_sesion = :token_sesion");
            $stmt->execute([
                ':usuario_id'   => $_SESSION['user_id'],
                ':token_sesion' => $_SESSION['session_token']
            ]);
        } catch (PDOException $e) {
            error_log("Error cerrando sesión en BD: " . $e->getMessage());
        }
    }

    $_SESSION = [];

    if (ini_get("session.use_cookies")) {
        $params = session_get_cookie_params();
        setcookie(session_name(), '', time() - 3600,
            $params["path"], $params["domain"],
            $params["secure"], $params["httponly"]
        );
    }

    session_destroy();
}
