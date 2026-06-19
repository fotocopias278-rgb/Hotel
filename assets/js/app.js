'use strict';

document.addEventListener('DOMContentLoaded', () => {
    // Auto-dismiss success alerts after 4 s
    document.querySelectorAll('.alert-success').forEach(el => {
        setTimeout(() => bootstrap.Alert.getOrCreateInstance(el).close(), 4000);
    });
});

// Toggle password visibility
function togglePass(id, pass) {
    const el  = document.getElementById('pass-' + id);
    const eye = document.getElementById('eye-'  + id);
    const showing = el.dataset.showing === '1';
    el.textContent   = showing ? '••••••••' : pass;
    el.dataset.showing = showing ? '0' : '1';
    eye.className    = showing ? 'bi bi-eye' : 'bi bi-eye-slash';
}

// Copy to clipboard with icon feedback
function copiar(texto, btn) {
    navigator.clipboard.writeText(texto).then(() => {
        const icon = btn.querySelector('i');
        const prev = icon.className;
        icon.className = 'bi bi-clipboard-check copied';
        setTimeout(() => { icon.className = prev; }, 2000);
    }).catch(() => alert('No se pudo copiar.'));
}
