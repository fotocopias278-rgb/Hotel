<?php
require_once '../config/conexion.php';

if (!isAuthenticated() || !isAdmin()) {
    header('Location: ../login.php');
    exit;
}

$db = getDB();

$SERVICIOS = ['Netflix','Disney+','Prime Video','HBO Max','Apple TV+','Paramount+','Crunchyroll','Spotify','YouTube Premium','Otro'];

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    if (!validateCSRFToken($_POST['csrf_token'] ?? '')) {
        $_SESSION['flash_error'] = 'Token de seguridad inválido.';
    } else {
        $action = $_POST['action'] ?? '';

        if (in_array($action, ['crear','editar'])) {
            $servicio   = sanitizeInput($_POST['servicio']          ?? '');
            $correo     = sanitizeInput($_POST['correo_streaming']  ?? '');
            $pass       = sanitizeInput($_POST['password_streaming']?? '');
            $perfil     = sanitizeInput($_POST['perfil']            ?? '') ?: null;
            $duracion   = max(1, (int)($_POST['duracion_dias']      ?? 30));
            $fechaIni   = $_POST['fecha_inicio']    ?? date('Y-m-d');
            $estado     = in_array($_POST['estado']??'', ['disponible','asignada','vencida','bloqueada'])
                          ? $_POST['estado'] : 'disponible';
            $fechaVenc  = date('Y-m-d', strtotime($fechaIni . " +{$duracion} days"));

            if (!$servicio || !$correo || !$pass) {
                $_SESSION['flash_error'] = 'Servicio, correo y contraseña son obligatorios.';
            } else {
                try {
                    if ($action === 'crear') {
                        $s = $db->prepare(
                            "INSERT INTO cuentas (servicio,correo_streaming,password_streaming,perfil,duracion_dias,fecha_inicio,fecha_vencimiento,estado)
                             VALUES (:sv,:c,:p,:pf,:d,:fi,:fv,:e)"
                        );
                        $s->execute([':sv'=>$servicio,':c'=>$correo,':p'=>$pass,':pf'=>$perfil,
                                     ':d'=>$duracion,':fi'=>$fechaIni,':fv'=>$fechaVenc,':e'=>$estado]);
                        logAudit($_SESSION['user_id'], 'CREAR_CUENTA', 'cuentas', $db->lastInsertId());
                        $_SESSION['flash_success'] = 'Cuenta creada.';
                    } else {
                        $id = (int)($_POST['id'] ?? 0);
                        $s = $db->prepare(
                            "UPDATE cuentas SET servicio=:sv,correo_streaming=:c,password_streaming=:p,perfil=:pf,
                             duracion_dias=:d,fecha_inicio=:fi,fecha_vencimiento=:fv,estado=:e WHERE id=:id"
                        );
                        $s->execute([':sv'=>$servicio,':c'=>$correo,':p'=>$pass,':pf'=>$perfil,
                                     ':d'=>$duracion,':fi'=>$fechaIni,':fv'=>$fechaVenc,':e'=>$estado,':id'=>$id]);
                        logAudit($_SESSION['user_id'], 'EDITAR_CUENTA', 'cuentas', $id);
                        $_SESSION['flash_success'] = 'Cuenta actualizada.';
                    }
                } catch (PDOException $e) {
                    error_log($e->getMessage());
                    $_SESSION['flash_error'] = 'Error al guardar la cuenta.';
                }
            }

        } elseif ($action === 'eliminar') {
            $id = (int)($_POST['id'] ?? 0);
            try {
                $db->prepare("DELETE FROM cuentas WHERE id=:id")->execute([':id'=>$id]);
                logAudit($_SESSION['user_id'], 'ELIMINAR_CUENTA', 'cuentas', $id);
                $_SESSION['flash_success'] = 'Cuenta eliminada.';
            } catch (PDOException $e) {
                $_SESSION['flash_error'] = 'No se puede eliminar: tiene asignaciones asociadas.';
            }
        }
    }
    header('Location: cuentas.php');
    exit;
}

$mensaje = $_SESSION['flash_success'] ?? ''; unset($_SESSION['flash_success']);
$error   = $_SESSION['flash_error']   ?? ''; unset($_SESSION['flash_error']);

$cuentas = $db->query("SELECT * FROM cuentas ORDER BY id DESC")->fetchAll();

$csrf = generateCSRFToken();
$pageTitle   = 'Cuentas Streaming';
$currentPage = 'cuentas';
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
    <h4 class="mb-0 fw-bold"><i class="bi bi-collection-play me-2"></i>Cuentas Streaming <span class="badge bg-primary"><?= count($cuentas) ?></span></h4>
    <button class="btn btn-primary" data-bs-toggle="modal" data-bs-target="#modalCuenta" onclick="abrirCrear()">
        <i class="bi bi-plus-circle me-1"></i>Nueva Cuenta
    </button>
</div>

<div class="card border-0 shadow-sm">
    <div class="card-body p-0">
        <div class="table-responsive">
            <table class="table table-hover align-middle mb-0">
                <thead class="table-light">
                    <tr><th>Servicio</th><th>Correo streaming</th><th>Perfil</th><th>Duración</th><th>Inicio</th><th>Vencimiento</th><th>Estado</th><th class="text-end">Acciones</th></tr>
                </thead>
                <tbody>
                <?php foreach ($cuentas as $c):
                    $hoy = date('Y-m-d');
                    $vencida = $c['fecha_vencimiento'] < $hoy;
                    $eb = ['disponible'=>'success','asignada'=>'primary','vencida'=>'danger','bloqueada'=>'secondary'];
                ?>
                <tr class="<?= $vencida && $c['estado']!=='bloqueada' ? 'table-danger' : '' ?>">
                    <td class="fw-semibold"><?= escapeHtml($c['servicio']) ?></td>
                    <td class="small"><?= escapeHtml($c['correo_streaming']) ?></td>
                    <td class="small"><?= escapeHtml($c['perfil'] ?? '—') ?></td>
                    <td class="small"><?= $c['duracion_dias'] ?> días</td>
                    <td class="small"><?= date('d/m/Y', strtotime($c['fecha_inicio'])) ?></td>
                    <td class="small <?= $vencida ? 'text-danger fw-semibold' : '' ?>"><?= date('d/m/Y', strtotime($c['fecha_vencimiento'])) ?></td>
                    <td><span class="badge bg-<?= $eb[$c['estado']]??'secondary' ?>"><?= escapeHtml($c['estado']) ?></span></td>
                    <td class="text-end">
                        <button class="btn btn-sm btn-outline-primary me-1"
                                data-bs-toggle="modal" data-bs-target="#modalCuenta"
                                onclick='abrirEditar(<?= json_encode($c, JSON_HEX_TAG|JSON_HEX_QUOT) ?>)'>
                            <i class="bi bi-pencil"></i>
                        </button>
                        <form class="d-inline" method="POST"
                              onsubmit="return confirm('¿Eliminar cuenta de <?= escapeHtml(addslashes($c['servicio'])) ?>?')">
                            <input type="hidden" name="csrf_token" value="<?= escapeHtml($csrf) ?>">
                            <input type="hidden" name="action" value="eliminar">
                            <input type="hidden" name="id" value="<?= $c['id'] ?>">
                            <button class="btn btn-sm btn-outline-danger"><i class="bi bi-trash"></i></button>
                        </form>
                    </td>
                </tr>
                <?php endforeach; ?>
                <?php if (empty($cuentas)): ?>
                <tr><td colspan="8" class="text-center text-muted py-4">No hay cuentas registradas</td></tr>
                <?php endif; ?>
                </tbody>
            </table>
        </div>
    </div>
</div>

<!-- Modal Crear / Editar -->
<div class="modal fade" id="modalCuenta" tabindex="-1">
    <div class="modal-dialog modal-lg">
        <form class="modal-content" method="POST">
            <input type="hidden" name="csrf_token" value="<?= escapeHtml($csrf) ?>">
            <input type="hidden" name="action" id="mAction" value="crear">
            <input type="hidden" name="id"     id="mId"     value="">
            <div class="modal-header">
                <h5 class="modal-title fw-bold" id="mTitle">Nueva Cuenta</h5>
                <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
            </div>
            <div class="modal-body">
                <div class="row g-3">
                    <div class="col-md-6">
                        <label class="form-label">Servicio *</label>
                        <select class="form-select" name="servicio" id="mServicio" required>
                            <?php foreach ($SERVICIOS as $s): ?>
                            <option value="<?= escapeHtml($s) ?>"><?= escapeHtml($s) ?></option>
                            <?php endforeach; ?>
                        </select>
                    </div>
                    <div class="col-md-6">
                        <label class="form-label">Perfil</label>
                        <input type="text" class="form-control" name="perfil" id="mPerfil" placeholder="Ej: Pantalla 1">
                    </div>
                    <div class="col-md-6">
                        <label class="form-label">Correo streaming *</label>
                        <input type="email" class="form-control" name="correo_streaming" id="mCorreo" required>
                    </div>
                    <div class="col-md-6">
                        <label class="form-label">Contraseña streaming *</label>
                        <input type="text" class="form-control" name="password_streaming" id="mPass" required>
                    </div>
                    <div class="col-md-4">
                        <label class="form-label">Duración (días) *</label>
                        <input type="number" class="form-control" name="duracion_dias" id="mDuracion" value="30" min="1" required>
                    </div>
                    <div class="col-md-4">
                        <label class="form-label">Fecha inicio *</label>
                        <input type="date" class="form-control" name="fecha_inicio" id="mFechaIni" value="<?= date('Y-m-d') ?>" required>
                    </div>
                    <div class="col-md-4">
                        <label class="form-label">Estado</label>
                        <select class="form-select" name="estado" id="mEstado">
                            <option value="disponible">Disponible</option>
                            <option value="asignada">Asignada</option>
                            <option value="vencida">Vencida</option>
                            <option value="bloqueada">Bloqueada</option>
                        </select>
                    </div>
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
    document.getElementById('mTitle').textContent  = 'Nueva Cuenta';
    document.getElementById('mAction').value       = 'crear';
    document.getElementById('mId').value           = '';
    document.getElementById('mServicio').value     = 'Netflix';
    document.getElementById('mPerfil').value       = '';
    document.getElementById('mCorreo').value       = '';
    document.getElementById('mPass').value         = '';
    document.getElementById('mDuracion').value     = '30';
    document.getElementById('mFechaIni').value     = '<?= date('Y-m-d') ?>';
    document.getElementById('mEstado').value       = 'disponible';
    document.getElementById('mSubmit').textContent = 'Crear Cuenta';
}

function abrirEditar(c) {
    document.getElementById('mTitle').textContent  = 'Editar Cuenta';
    document.getElementById('mAction').value       = 'editar';
    document.getElementById('mId').value           = c.id;
    document.getElementById('mServicio').value     = c.servicio;
    document.getElementById('mPerfil').value       = c.perfil ?? '';
    document.getElementById('mCorreo').value       = c.correo_streaming;
    document.getElementById('mPass').value         = c.password_streaming;
    document.getElementById('mDuracion').value     = c.duracion_dias;
    document.getElementById('mFechaIni').value     = c.fecha_inicio;
    document.getElementById('mEstado').value       = c.estado;
    document.getElementById('mSubmit').textContent = 'Guardar Cambios';
}
</script>

<?php require_once '../includes/footer.php'; ?>
