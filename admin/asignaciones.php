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

        if ($action === 'asignar') {
            $userId    = (int)($_POST['usuario_id']   ?? 0);
            $cuentaId  = (int)($_POST['cuenta_id']    ?? 0);
            $fechaVenc = $_POST['fecha_vencimiento']  ?? '';

            if (!$userId || !$cuentaId || !$fechaVenc) {
                $_SESSION['flash_error'] = 'Completa todos los campos.';
            } elseif (strtotime($fechaVenc) <= time()) {
                $_SESSION['flash_error'] = 'La fecha de vencimiento debe ser futura.';
            } else {
                try {
                    $db->beginTransaction();

                    // Check account is still available
                    $c = $db->prepare("SELECT estado FROM cuentas WHERE id=:id FOR UPDATE");
                    $c->execute([':id'=>$cuentaId]);
                    $cuenta = $c->fetch();

                    if (!$cuenta || $cuenta['estado'] !== 'disponible') {
                        $db->rollBack();
                        $_SESSION['flash_error'] = 'La cuenta ya no está disponible.';
                    } else {
                        $db->prepare(
                            "INSERT INTO asignaciones (usuario_id,cuenta_id,fecha_vencimiento_asignacion)
                             VALUES (:u,:c,:fv)"
                        )->execute([':u'=>$userId,':c'=>$cuentaId,':fv'=>$fechaVenc]);

                        $db->prepare("UPDATE cuentas SET estado='asignada' WHERE id=:id")
                           ->execute([':id'=>$cuentaId]);

                        $db->commit();
                        logAudit($_SESSION['user_id'], 'ASIGNAR_CUENTA', 'asignaciones', $db->lastInsertId());
                        $_SESSION['flash_success'] = 'Cuenta asignada correctamente.';
                    }
                } catch (PDOException $e) {
                    $db->rollBack();
                    $_SESSION['flash_error'] = $e->errorInfo[1] == 1062
                        ? 'Ese usuario ya tiene esta cuenta asignada.'
                        : 'Error al crear la asignación.';
                    error_log($e->getMessage());
                }
            }

        } elseif ($action === 'revocar') {
            $id = (int)($_POST['id'] ?? 0);
            try {
                $db->beginTransaction();

                $a = $db->prepare("SELECT cuenta_id FROM asignaciones WHERE id=:id");
                $a->execute([':id'=>$id]);
                $asig = $a->fetch();

                if ($asig) {
                    $db->prepare("UPDATE asignaciones SET estado='revocada' WHERE id=:id")
                       ->execute([':id'=>$id]);

                    // Only free account if no other active assignments exist
                    $otros = $db->prepare(
                        "SELECT COUNT(*) FROM asignaciones WHERE cuenta_id=:cid AND estado='activa' AND id!=:id"
                    );
                    $otros->execute([':cid'=>$asig['cuenta_id'],':id'=>$id]);

                    if ($otros->fetchColumn() == 0) {
                        $db->prepare("UPDATE cuentas SET estado='disponible' WHERE id=:cid")
                           ->execute([':cid'=>$asig['cuenta_id']]);
                    }
                }

                $db->commit();
                logAudit($_SESSION['user_id'], 'REVOCAR_ASIGNACION', 'asignaciones', $id);
                $_SESSION['flash_success'] = 'Asignación revocada.';
            } catch (PDOException $e) {
                $db->rollBack();
                $_SESSION['flash_error'] = 'Error al revocar la asignación.';
            }
        }
    }
    header('Location: asignaciones.php');
    exit;
}

$mensaje = $_SESSION['flash_success'] ?? ''; unset($_SESSION['flash_success']);
$error   = $_SESSION['flash_error']   ?? ''; unset($_SESSION['flash_error']);

// All assignments with full info
$asignaciones = $db->query(
    "SELECT a.id, a.estado, a.fecha_asignacion, a.fecha_vencimiento_asignacion,
            u.id usuario_id, u.nombre usuario_nombre, u.correo_personal usuario_correo,
            c.id cuenta_id, c.servicio, c.perfil
     FROM asignaciones a
     JOIN usuarios u ON a.usuario_id = u.id
     JOIN cuentas  c ON a.cuenta_id  = c.id
     ORDER BY a.fecha_asignacion DESC"
)->fetchAll();

// For the "new assignment" modal
$usuariosActivos   = $db->query("SELECT id, nombre, correo_personal FROM usuarios WHERE estado='activo' ORDER BY nombre")->fetchAll();
$cuentasDisponibles = $db->query("SELECT id, servicio, correo_streaming, perfil FROM cuentas WHERE estado='disponible' ORDER BY servicio")->fetchAll();

$csrf = generateCSRFToken();
$pageTitle   = 'Asignaciones';
$currentPage = 'asignaciones';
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
    <h4 class="mb-0 fw-bold"><i class="bi bi-link-45deg me-2"></i>Asignaciones <span class="badge bg-primary"><?= count($asignaciones) ?></span></h4>
    <button class="btn btn-primary" data-bs-toggle="modal" data-bs-target="#modalAsignar"
            <?= empty($cuentasDisponibles) || empty($usuariosActivos) ? 'disabled title="Sin usuarios activos o cuentas disponibles"' : '' ?>>
        <i class="bi bi-plus-circle me-1"></i>Nueva Asignación
    </button>
</div>

<?php if (empty($cuentasDisponibles)): ?>
<div class="alert alert-warning"><i class="bi bi-info-circle me-1"></i>No hay cuentas disponibles para asignar. <a href="cuentas.php">Agrega cuentas</a> primero.</div>
<?php endif; ?>

<div class="card border-0 shadow-sm">
    <div class="card-body p-0">
        <div class="table-responsive">
            <table class="table table-hover align-middle mb-0">
                <thead class="table-light">
                    <tr><th>Usuario</th><th>Servicio</th><th>Perfil</th><th>Asignado</th><th>Vence</th><th>Estado</th><th class="text-end">Acciones</th></tr>
                </thead>
                <tbody>
                <?php foreach ($asignaciones as $a):
                    $hoy    = date('Y-m-d');
                    $vencida = $a['fecha_vencimiento_asignacion'] < $hoy;
                    $eb = ['activa'=>'success','vencida'=>'danger','revocada'=>'secondary'];
                ?>
                <tr>
                    <td>
                        <div class="fw-semibold small"><?= escapeHtml($a['usuario_nombre']) ?></div>
                        <div class="text-muted" style="font-size:.75rem"><?= escapeHtml($a['usuario_correo']) ?></div>
                    </td>
                    <td><?= escapeHtml($a['servicio']) ?></td>
                    <td class="small"><?= escapeHtml($a['perfil'] ?? '—') ?></td>
                    <td class="small text-muted"><?= date('d/m/Y', strtotime($a['fecha_asignacion'])) ?></td>
                    <td class="small <?= $vencida && $a['estado']==='activa' ? 'text-danger fw-semibold' : '' ?>">
                        <?= date('d/m/Y', strtotime($a['fecha_vencimiento_asignacion'])) ?>
                    </td>
                    <td><span class="badge bg-<?= $eb[$a['estado']]??'secondary' ?>"><?= escapeHtml($a['estado']) ?></span></td>
                    <td class="text-end">
                        <?php if ($a['estado'] === 'activa'): ?>
                        <form class="d-inline" method="POST"
                              onsubmit="return confirm('¿Revocar esta asignación?')">
                            <input type="hidden" name="csrf_token" value="<?= escapeHtml($csrf) ?>">
                            <input type="hidden" name="action" value="revocar">
                            <input type="hidden" name="id" value="<?= $a['id'] ?>">
                            <button class="btn btn-sm btn-outline-danger">
                                <i class="bi bi-x-circle me-1"></i>Revocar
                            </button>
                        </form>
                        <?php else: ?>
                        <span class="text-muted small">—</span>
                        <?php endif; ?>
                    </td>
                </tr>
                <?php endforeach; ?>
                <?php if (empty($asignaciones)): ?>
                <tr><td colspan="7" class="text-center text-muted py-4">No hay asignaciones registradas</td></tr>
                <?php endif; ?>
                </tbody>
            </table>
        </div>
    </div>
</div>

<!-- Modal Nueva Asignación -->
<div class="modal fade" id="modalAsignar" tabindex="-1">
    <div class="modal-dialog">
        <form class="modal-content" method="POST">
            <input type="hidden" name="csrf_token" value="<?= escapeHtml($csrf) ?>">
            <input type="hidden" name="action" value="asignar">
            <div class="modal-header">
                <h5 class="modal-title fw-bold">Nueva Asignación</h5>
                <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
            </div>
            <div class="modal-body">
                <div class="mb-3">
                    <label class="form-label">Usuario *</label>
                    <select class="form-select" name="usuario_id" required>
                        <option value="">— Seleccionar usuario —</option>
                        <?php foreach ($usuariosActivos as $u): ?>
                        <option value="<?= $u['id'] ?>"><?= escapeHtml($u['nombre']) ?> (<?= escapeHtml($u['correo_personal']) ?>)</option>
                        <?php endforeach; ?>
                    </select>
                </div>
                <div class="mb-3">
                    <label class="form-label">Cuenta disponible *</label>
                    <select class="form-select" name="cuenta_id" required>
                        <option value="">— Seleccionar cuenta —</option>
                        <?php foreach ($cuentasDisponibles as $c): ?>
                        <option value="<?= $c['id'] ?>">
                            <?= escapeHtml($c['servicio']) ?>
                            <?= $c['perfil'] ? '— '.escapeHtml($c['perfil']) : '' ?>
                            (<?= escapeHtml($c['correo_streaming']) ?>)
                        </option>
                        <?php endforeach; ?>
                    </select>
                </div>
                <div class="mb-0">
                    <label class="form-label">Fecha de vencimiento *</label>
                    <input type="date" class="form-control" name="fecha_vencimiento"
                           value="<?= date('Y-m-d', strtotime('+30 days')) ?>"
                           min="<?= date('Y-m-d', strtotime('+1 day')) ?>" required>
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-light" data-bs-dismiss="modal">Cancelar</button>
                <button type="submit" class="btn btn-primary"><i class="bi bi-link me-1"></i>Asignar</button>
            </div>
        </form>
    </div>
</div>

<?php require_once '../includes/footer.php'; ?>
