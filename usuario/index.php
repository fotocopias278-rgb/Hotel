<?php
require_once '../config/conexion.php';

if (!isAuthenticated()) {
    header('Location: ../login.php');
    exit;
}

// Redirect admins to their panel
if (isAdmin()) {
    header('Location: ../admin/index.php');
    exit;
}

$db     = getDB();
$userId = (int)$_SESSION['user_id'];
updateSessionActivity($userId);

$stmt = $db->prepare(
    "SELECT a.id, a.estado, a.fecha_vencimiento_asignacion,
            c.servicio, c.correo_streaming, c.password_streaming, c.perfil
     FROM asignaciones a
     JOIN cuentas c ON a.cuenta_id = c.id
     WHERE a.usuario_id = :uid
     ORDER BY (a.estado = 'activa') DESC, a.fecha_vencimiento_asignacion ASC"
);
$stmt->execute([':uid' => $userId]);
$cuentas = $stmt->fetchAll();

$pageTitle   = 'Mis Cuentas';
$currentPage = 'mis-cuentas';
$basePath    = '../';
require_once '../includes/header.php';
?>

<div class="mb-4">
    <h4 class="fw-bold mb-0"><i class="bi bi-collection-play me-2"></i>Mis Cuentas de Streaming</h4>
    <p class="text-muted mt-1">Bienvenido, <?= escapeHtml($_SESSION['user_name'] ?? '') ?>.</p>
</div>

<?php if (empty($cuentas)): ?>
<div class="text-center py-5">
    <i class="bi bi-inbox display-4 text-muted"></i>
    <p class="mt-3 text-muted">No tienes cuentas asignadas aún.<br>Contacta al administrador.</p>
</div>
<?php else: ?>
<div class="row g-4">
    <?php foreach ($cuentas as $c):
        $hoy     = date('Y-m-d');
        $vencida = $c['fecha_vencimiento_asignacion'] < $hoy;
        $activa  = $c['estado'] === 'activa' && !$vencida;
        $dias    = (int) ceil((strtotime($c['fecha_vencimiento_asignacion']) - time()) / 86400);
        $cardClasses = 'streaming-card ' . ($vencida ? 'vencida' : '') . ($c['estado']==='revocada' ? ' revocada' : '');
    ?>
    <div class="col-md-6 col-xl-4">
        <div class="card border-0 shadow-sm h-100 <?= $cardClasses ?>">
            <div class="card-header bg-white d-flex justify-content-between align-items-center py-3">
                <span class="fw-bold fs-5"><?= escapeHtml($c['servicio']) ?></span>
                <?php if ($activa): ?>
                    <span class="badge bg-success">Activa</span>
                <?php elseif ($vencida && $c['estado']==='activa'): ?>
                    <span class="badge bg-danger">Vencida</span>
                <?php else: ?>
                    <span class="badge bg-secondary text-capitalize"><?= escapeHtml($c['estado']) ?></span>
                <?php endif; ?>
            </div>
            <div class="card-body">
                <?php if ($c['perfil']): ?>
                <div class="mb-3">
                    <div class="text-muted small mb-1">Perfil</div>
                    <div class="fw-semibold"><?= escapeHtml($c['perfil']) ?></div>
                </div>
                <?php endif; ?>

                <div class="mb-3">
                    <div class="text-muted small mb-1">Correo</div>
                    <div class="d-flex align-items-center gap-2">
                        <span class="font-monospace small"><?= escapeHtml($c['correo_streaming']) ?></span>
                        <button class="btn btn-sm btn-link p-0 text-secondary"
                                onclick="copiar('<?= escapeHtml(addslashes($c['correo_streaming'])) ?>', this)"
                                title="Copiar correo">
                            <i class="bi bi-clipboard"></i>
                        </button>
                    </div>
                </div>

                <div class="mb-3">
                    <div class="text-muted small mb-1">Contraseña</div>
                    <div class="d-flex align-items-center gap-2">
                        <span class="font-monospace small" id="pass-<?= $c['id'] ?>" data-showing="0">••••••••</span>
                        <button class="btn btn-sm btn-link p-0 text-secondary"
                                onclick="togglePass(<?= $c['id'] ?>, '<?= escapeHtml(addslashes($c['password_streaming'])) ?>')"
                                title="Mostrar/ocultar">
                            <i class="bi bi-eye" id="eye-<?= $c['id'] ?>"></i>
                        </button>
                        <button class="btn btn-sm btn-link p-0 text-secondary"
                                onclick="copiar('<?= escapeHtml(addslashes($c['password_streaming'])) ?>', this)"
                                title="Copiar contraseña">
                            <i class="bi bi-clipboard"></i>
                        </button>
                    </div>
                </div>

                <hr class="my-2">

                <div class="d-flex justify-content-between align-items-center">
                    <div class="text-muted small">
                        <i class="bi bi-calendar-event me-1"></i>
                        Vence <?= date('d/m/Y', strtotime($c['fecha_vencimiento_asignacion'])) ?>
                    </div>
                    <?php if ($activa && $dias >= 0): ?>
                    <span class="badge bg-<?= $dias <= 7 ? 'warning text-dark' : 'light text-dark border' ?>">
                        <?= $dias === 0 ? 'Vence hoy' : $dias.' día'.($dias!==1?'s':'') ?>
                    </span>
                    <?php endif; ?>
                </div>
            </div>
        </div>
    </div>
    <?php endforeach; ?>
</div>
<?php endif; ?>

<?php require_once '../includes/footer.php'; ?>
