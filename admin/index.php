<?php
require_once '../config/conexion.php';

if (!isAuthenticated() || !isAdmin()) {
    header('Location: ../login.php');
    exit;
}

$db = getDB();
updateSessionActivity($_SESSION['user_id']);

// Stats
$su = $db->query("SELECT COUNT(*) total, SUM(estado='activo') activos FROM usuarios")->fetch();
$sc = $db->query("SELECT COUNT(*) total, SUM(estado='disponible') disponibles, SUM(estado='vencida') vencidas FROM cuentas")->fetch();
$sa = $db->query("SELECT COUNT(*) total, SUM(estado='activa') activas FROM asignaciones")->fetch();

// Últimas 8 asignaciones
$ultimas = $db->query(
    "SELECT a.id, u.nombre usuario, u.correo_personal correo,
            c.servicio, c.perfil, a.fecha_vencimiento_asignacion, a.estado
     FROM asignaciones a
     JOIN usuarios u ON a.usuario_id = u.id
     JOIN cuentas  c ON a.cuenta_id  = c.id
     ORDER BY a.fecha_asignacion DESC LIMIT 8"
)->fetchAll();

// Cuentas próximas a vencer (≤7 días)
$porVencer = $db->query(
    "SELECT servicio, correo_streaming, fecha_vencimiento, DATEDIFF(fecha_vencimiento, CURDATE()) dias
     FROM cuentas
     WHERE estado = 'disponible' AND DATEDIFF(fecha_vencimiento, CURDATE()) BETWEEN 0 AND 7
     ORDER BY fecha_vencimiento ASC"
)->fetchAll();

$pageTitle   = 'Dashboard';
$currentPage = 'dashboard';
$basePath    = '../';
require_once '../includes/header.php';
?>

<!-- Stat cards -->
<div class="row g-4 mb-4">
    <?php
    $cards = [
        ['icon'=>'people-fill',        'color'=>'primary', 'val'=>$su['total'],       'label'=>'Usuarios',    'sub'=>$su['activos'].' activos'],
        ['icon'=>'collection-play-fill','color'=>'success', 'val'=>$sc['total'],       'label'=>'Cuentas',     'sub'=>$sc['disponibles'].' disponibles'],
        ['icon'=>'link-45deg',          'color'=>'info',    'val'=>$sa['total'],       'label'=>'Asignaciones','sub'=>$sa['activas'].' activas'],
        ['icon'=>'exclamation-triangle','color'=>'danger',  'val'=>$sc['vencidas'],    'label'=>'Cuentas vencidas', 'sub'=>'Requieren renovación'],
    ];
    foreach ($cards as $c): ?>
    <div class="col-6 col-lg-3">
        <div class="card border-0 shadow-sm h-100">
            <div class="card-body d-flex align-items-center gap-3">
                <div class="stat-icon bg-<?= $c['color'] ?> bg-opacity-10">
                    <i class="bi bi-<?= $c['icon'] ?> text-<?= $c['color'] ?>"></i>
                </div>
                <div>
                    <div class="fs-2 fw-bold lh-1"><?= $c['val'] ?></div>
                    <div class="text-muted small"><?= $c['label'] ?></div>
                    <div class="text-<?= $c['color'] ?> small"><?= $c['sub'] ?></div>
                </div>
            </div>
        </div>
    </div>
    <?php endforeach; ?>
</div>

<div class="row g-4">
    <!-- Últimas asignaciones -->
    <div class="col-lg-8">
        <div class="card border-0 shadow-sm">
            <div class="card-header bg-white fw-semibold">
                <i class="bi bi-clock-history me-2 text-primary"></i>Últimas asignaciones
            </div>
            <div class="card-body p-0">
                <div class="table-responsive">
                    <table class="table table-hover mb-0">
                        <thead class="table-light">
                            <tr>
                                <th>Usuario</th><th>Servicio</th><th>Perfil</th><th>Vence</th><th>Estado</th>
                            </tr>
                        </thead>
                        <tbody>
                            <?php foreach ($ultimas as $r):
                                $badges = ['activa'=>'success','vencida'=>'danger','revocada'=>'secondary'];
                            ?>
                            <tr>
                                <td>
                                    <div class="fw-semibold small"><?= escapeHtml($r['usuario']) ?></div>
                                    <div class="text-muted" style="font-size:.75rem"><?= escapeHtml($r['correo']) ?></div>
                                </td>
                                <td><?= escapeHtml($r['servicio']) ?></td>
                                <td><?= escapeHtml($r['perfil'] ?? '—') ?></td>
                                <td class="small"><?= date('d/m/Y', strtotime($r['fecha_vencimiento_asignacion'])) ?></td>
                                <td><span class="badge bg-<?= $badges[$r['estado']] ?? 'secondary' ?>"><?= escapeHtml($r['estado']) ?></span></td>
                            </tr>
                            <?php endforeach; ?>
                            <?php if (empty($ultimas)): ?>
                            <tr><td colspan="5" class="text-center text-muted py-4">Sin asignaciones aún</td></tr>
                            <?php endif; ?>
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
    </div>

    <!-- Cuentas por vencer -->
    <div class="col-lg-4">
        <div class="card border-0 shadow-sm">
            <div class="card-header bg-white fw-semibold">
                <i class="bi bi-alarm me-2 text-warning"></i>Por vencer (≤7 días)
            </div>
            <div class="card-body p-0">
                <?php if (empty($porVencer)): ?>
                <p class="text-muted text-center py-4 mb-0"><i class="bi bi-check-circle text-success me-1"></i>Todo en orden</p>
                <?php else: ?>
                <ul class="list-group list-group-flush">
                    <?php foreach ($porVencer as $pv): ?>
                    <li class="list-group-item">
                        <div class="fw-semibold small"><?= escapeHtml($pv['servicio']) ?></div>
                        <div class="text-muted" style="font-size:.75rem"><?= escapeHtml($pv['correo_streaming']) ?></div>
                        <span class="badge bg-<?= $pv['dias'] <= 2 ? 'danger' : 'warning' ?> mt-1">
                            <?= $pv['dias'] === 0 ? 'Vence hoy' : 'En '.$pv['dias'].' día'.($pv['dias']!==1?'s':'') ?>
                        </span>
                    </li>
                    <?php endforeach; ?>
                </ul>
                <?php endif; ?>
            </div>
        </div>
    </div>
</div>

<?php require_once '../includes/footer.php'; ?>
