<?php
require_once '../config/conexion.php';

if (!isAuthenticated() || !isAdmin()) {
    header('Location: ../login.php');
    exit;
}

$db = getDB();

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    if (!validateCSRFToken($_POST['csrf_token'] ?? '')) {
        $_SESSION['flash_error'] = 'Token de seguridad inválido.';
    } else {
        $action = $_POST['action'] ?? '';

        if ($action === 'crear') {
            $nombre   = sanitizeInput($_POST['nombre']   ?? '');
            $celular  = sanitizeInput($_POST['celular']  ?? '');
            $correo   = sanitizeInput($_POST['correo']   ?? '');
            $password = $_POST['password'] ?? '';
            $rol      = in_array($_POST['rol'] ?? '', ['usuario','administrador']) ? $_POST['rol'] : 'usuario';

            if (!$nombre || !$celular || !$correo || !$password) {
                $_SESSION['flash_error'] = 'Todos los campos son obligatorios.';
            } elseif (!isValidEmail($correo)) {
                $_SESSION['flash_error'] = 'Correo inválido.';
            } elseif (!isValidCelular($celular)) {
                $_SESSION['flash_error'] = 'Celular inválido.';
            } elseif (strlen($password) < 8) {
                $_SESSION['flash_error'] = 'La contraseña debe tener al menos 8 caracteres.';
            } else {
                try {
                    $codigo = strtoupper(bin2hex(random_bytes(8)));
                    $stmt = $db->prepare(
                        "INSERT INTO usuarios (nombre, celular, correo_personal, password_hash, codigo_unico_sistema, rol)
                         VALUES (:n,:cel,:cor,:hash,:cod,:rol)"
                    );
                    $stmt->execute([':n'=>$nombre,':cel'=>$celular,':cor'=>$correo,
                                    ':hash'=>password_hash($password,PASSWORD_BCRYPT),':cod'=>$codigo,':rol'=>$rol]);
                    logAudit($_SESSION['user_id'], 'CREAR_USUARIO', 'usuarios', $db->lastInsertId());
                    $_SESSION['flash_success'] = 'Usuario creado correctamente.';
                } catch (PDOException $e) {
                    $_SESSION['flash_error'] = $e->errorInfo[1] == 1062 ? 'El correo ya está registrado.' : 'Error al crear el usuario.';
                }
            }

        } elseif ($action === 'editar') {
            $id      = (int) ($_POST['id']     ?? 0);
            $nombre  = sanitizeInput($_POST['nombre']  ?? '');
            $celular = sanitizeInput($_POST['celular'] ?? '');
            $correo  = sanitizeInput($_POST['correo']  ?? '');
            $rol     = in_array($_POST['rol'] ?? '', ['usuario','administrador']) ? $_POST['rol'] : 'usuario';
            $password = $_POST['password'] ?? '';

            if (!$id || !$nombre || !$celular || !$correo) {
                $_SESSION['flash_error'] = 'Datos incompletos.';
            } elseif (!isValidEmail($correo)) {
                $_SESSION['flash_error'] = 'Correo inválido.';
            } elseif ($password !== '' && strlen($password) < 8) {
                $_SESSION['flash_error'] = 'La contraseña debe tener al menos 8 caracteres.';
            } else {
                try {
                    if ($password !== '') {
                        $stmt = $db->prepare("UPDATE usuarios SET nombre=:n,celular=:cel,correo_personal=:cor,rol=:rol,password_hash=:hash WHERE id=:id");
                        $stmt->execute([':n'=>$nombre,':cel'=>$celular,':cor'=>$correo,':rol'=>$rol,
                                        ':hash'=>password_hash($password,PASSWORD_BCRYPT),':id'=>$id]);
                    } else {
                        $stmt = $db->prepare("UPDATE usuarios SET nombre=:n,celular=:cel,correo_personal=:cor,rol=:rol WHERE id=:id");
                        $stmt->execute([':n'=>$nombre,':cel'=>$celular,':cor'=>$correo,':rol'=>$rol,':id'=>$id]);
                    }
                    logAudit($_SESSION['user_id'], 'EDITAR_USUARIO', 'usuarios', $id);
                    $_SESSION['flash_success'] = 'Usuario actualizado.';
                } catch (PDOException $e) {
                    $_SESSION['flash_error'] = $e->errorInfo[1] == 1062 ? 'El correo ya está registrado.' : 'Error al actualizar.';
                }
            }

        } elseif ($action === 'toggle') {
            $id = (int) ($_POST['id'] ?? 0);
            try {
                $u = $db->query("SELECT estado FROM usuarios WHERE id=$id")->fetch();
                if ($u) {
                    $nuevo = $u['estado'] === 'activo' ? 'inactivo' : 'activo';
                    $db->prepare("UPDATE usuarios SET estado=:e WHERE id=:id")->execute([':e'=>$nuevo,':id'=>$id]);
                    logAudit($_SESSION['user_id'], 'TOGGLE_USUARIO', 'usuarios', $id);
                    $_SESSION['flash_success'] = 'Estado actualizado.';
                }
            } catch (PDOException $e) {
                $_SESSION['flash_error'] = 'Error al actualizar el estado.';
            }

        } elseif ($action === 'eliminar') {
            $id = (int) ($_POST['id'] ?? 0);
            if ($id === (int) $_SESSION['user_id']) {
                $_SESSION['flash_error'] = 'No puedes eliminar tu propio usuario.';
            } else {
                try {
                    $db->prepare("DELETE FROM usuarios WHERE id=:id")->execute([':id'=>$id]);
                    logAudit($_SESSION['user_id'], 'ELIMINAR_USUARIO', 'usuarios', $id);
                    $_SESSION['flash_success'] = 'Usuario eliminado.';
                } catch (PDOException $e) {
                    $_SESSION['flash_error'] = 'Error al eliminar el usuario.';
                }
            }
        }
    }
    header('Location: usuarios.php');
    exit;
}

$mensaje = $_SESSION['flash_success'] ?? ''; unset($_SESSION['flash_success']);
$error   = $_SESSION['flash_error']   ?? ''; unset($_SESSION['flash_error']);

$usuarios = $db->query(
    "SELECT id, nombre, celular, correo_personal, codigo_unico_sistema, rol, estado, fecha_creacion FROM usuarios ORDER BY id DESC"
)->fetchAll();

$csrf = generateCSRFToken();
$pageTitle   = 'Usuarios';
$currentPage = 'usuarios';
$basePath    = '../';
require_once '../includes/header.php';
?>

<?php if ($mensaje): ?>
<div class="alert alert-success alert-dismissible fade show"><i class="bi bi-check-circle me-1"></i><?= escapeHtml($mensaje) ?><button class="btn-close" data-bs-dismiss="alert"></button></div>
<?php endif; ?>
<?php if ($error): ?>
<div class="alert alert-danger alert-dismissible fade show"><i class="bi bi-exclamation-circle me-1"></i><?= escapeHtml($error) ?><button class="btn-close" data-bs-dismiss="alert"></button></div>
<?php endif; ?>

<div class="d-flex justify-content-between align-items-center mb-4">
    <h4 class="mb-0 fw-bold"><i class="bi bi-people me-2"></i>Usuarios <span class="badge bg-primary"><?= count($usuarios) ?></span></h4>
    <button class="btn btn-primary" data-bs-toggle="modal" data-bs-target="#modalUsuario" onclick="abrirCrear()">
        <i class="bi bi-person-plus me-1"></i>Nuevo Usuario
    </button>
</div>

<div class="card border-0 shadow-sm">
    <div class="card-body p-0">
        <div class="table-responsive">
            <table class="table table-hover align-middle mb-0">
                <thead class="table-light">
                    <tr><th>Nombre / Correo</th><th>Celular</th><th>Código</th><th>Rol</th><th>Estado</th><th>Registro</th><th class="text-end">Acciones</th></tr>
                </thead>
                <tbody>
                <?php foreach ($usuarios as $u): ?>
                <tr>
                    <td>
                        <div class="fw-semibold"><?= escapeHtml($u['nombre']) ?></div>
                        <div class="text-muted small"><?= escapeHtml($u['correo_personal']) ?></div>
                    </td>
                    <td class="small"><?= escapeHtml($u['celular']) ?></td>
                    <td><code class="small"><?= escapeHtml($u['codigo_unico_sistema']) ?></code></td>
                    <td><span class="badge bg-<?= $u['rol']==='administrador'?'primary':'secondary' ?>"><?= escapeHtml($u['rol']) ?></span></td>
                    <td>
                        <?php $eb=['activo'=>'success','inactivo'=>'secondary','suspendido'=>'danger']; ?>
                        <span class="badge bg-<?= $eb[$u['estado']]??'secondary' ?>"><?= escapeHtml($u['estado']) ?></span>
                    </td>
                    <td class="small text-muted"><?= date('d/m/Y', strtotime($u['fecha_creacion'])) ?></td>
                    <td class="text-end">
                        <button class="btn btn-sm btn-outline-primary me-1"
                                data-bs-toggle="modal" data-bs-target="#modalUsuario"
                                onclick='abrirEditar(<?= json_encode($u, JSON_HEX_TAG|JSON_HEX_QUOT) ?>)'>
                            <i class="bi bi-pencil"></i>
                        </button>
                        <form class="d-inline" method="POST">
                            <input type="hidden" name="csrf_token" value="<?= escapeHtml($csrf) ?>">
                            <input type="hidden" name="action" value="toggle">
                            <input type="hidden" name="id" value="<?= $u['id'] ?>">
                            <button class="btn btn-sm btn-outline-<?= $u['estado']==='activo'?'warning':'success' ?> me-1"
                                    title="<?= $u['estado']==='activo'?'Desactivar':'Activar' ?>">
                                <i class="bi bi-<?= $u['estado']==='activo'?'pause-fill':'play-fill' ?>"></i>
                            </button>
                        </form>
                        <?php if ($u['id'] != $_SESSION['user_id']): ?>
                        <form class="d-inline" method="POST" onsubmit="return confirm('¿Eliminar a <?= escapeHtml(addslashes($u['nombre'])) ?>?')">
                            <input type="hidden" name="csrf_token" value="<?= escapeHtml($csrf) ?>">
                            <input type="hidden" name="action" value="eliminar">
                            <input type="hidden" name="id" value="<?= $u['id'] ?>">
                            <button class="btn btn-sm btn-outline-danger"><i class="bi bi-trash"></i></button>
                        </form>
                        <?php endif; ?>
                    </td>
                </tr>
                <?php endforeach; ?>
                <?php if (empty($usuarios)): ?>
                <tr><td colspan="7" class="text-center text-muted py-4">No hay usuarios registrados</td></tr>
                <?php endif; ?>
                </tbody>
            </table>
        </div>
    </div>
</div>

<!-- Modal Crear / Editar -->
<div class="modal fade" id="modalUsuario" tabindex="-1">
    <div class="modal-dialog">
        <form class="modal-content" method="POST">
            <input type="hidden" name="csrf_token" value="<?= escapeHtml($csrf) ?>">
            <input type="hidden" name="action" id="mAction" value="crear">
            <input type="hidden" name="id"     id="mId"     value="">
            <div class="modal-header">
                <h5 class="modal-title fw-bold" id="mTitle">Nuevo Usuario</h5>
                <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
            </div>
            <div class="modal-body">
                <div class="mb-3">
                    <label class="form-label">Nombre completo *</label>
                    <input type="text" class="form-control" name="nombre" id="mNombre" required>
                </div>
                <div class="row g-3 mb-3">
                    <div class="col">
                        <label class="form-label">Correo *</label>
                        <input type="email" class="form-control" name="correo" id="mCorreo" required>
                    </div>
                    <div class="col">
                        <label class="form-label">Celular *</label>
                        <input type="text" class="form-control" name="celular" id="mCelular" required>
                    </div>
                </div>
                <div class="mb-3">
                    <label class="form-label" id="mPassLabel">Contraseña *</label>
                    <input type="password" class="form-control" name="password" id="mPass" minlength="8">
                    <div class="form-text" id="mPassHint">Mínimo 8 caracteres.</div>
                </div>
                <div class="mb-0">
                    <label class="form-label">Rol</label>
                    <select class="form-select" name="rol" id="mRol">
                        <option value="usuario">Usuario</option>
                        <option value="administrador">Administrador</option>
                    </select>
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-light" data-bs-dismiss="modal">Cancelar</button>
                <button type="submit" class="btn btn-primary" id="mSubmit">Crear</button>
            </div>
        </form>
    </div>
</div>

<script>
function abrirCrear() {
    document.getElementById('mTitle').textContent  = 'Nuevo Usuario';
    document.getElementById('mAction').value       = 'crear';
    document.getElementById('mId').value           = '';
    document.getElementById('mNombre').value       = '';
    document.getElementById('mCorreo').value       = '';
    document.getElementById('mCelular').value      = '';
    document.getElementById('mPass').value         = '';
    document.getElementById('mPass').required      = true;
    document.getElementById('mPassLabel').textContent = 'Contraseña *';
    document.getElementById('mPassHint').textContent  = 'Mínimo 8 caracteres.';
    document.getElementById('mRol').value          = 'usuario';
    document.getElementById('mSubmit').textContent = 'Crear Usuario';
}

function abrirEditar(u) {
    document.getElementById('mTitle').textContent  = 'Editar Usuario';
    document.getElementById('mAction').value       = 'editar';
    document.getElementById('mId').value           = u.id;
    document.getElementById('mNombre').value       = u.nombre;
    document.getElementById('mCorreo').value       = u.correo_personal;
    document.getElementById('mCelular').value      = u.celular;
    document.getElementById('mPass').value         = '';
    document.getElementById('mPass').required      = false;
    document.getElementById('mPassLabel').textContent = 'Nueva contraseña';
    document.getElementById('mPassHint').textContent  = 'Dejar vacío para no cambiar.';
    document.getElementById('mRol').value          = u.rol;
    document.getElementById('mSubmit').textContent = 'Guardar Cambios';
}
</script>

<?php require_once '../includes/footer.php'; ?>
