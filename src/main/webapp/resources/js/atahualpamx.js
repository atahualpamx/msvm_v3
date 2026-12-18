PrimeFaces.locales['es'] = {
    closeText: 'Cerrar',
    prevText: 'Anterior',
    nextText: 'Siguiente',
    monthNames: ['Enero', 'Febrero', 'Marzo', 'Abril', 'Mayo', 'Junio', 'Julio', 'Agosto', 'Septiembre', 'Octubre', 'Noviembre', 'Diciembre'],
    monthNamesShort: ['Ene', 'Feb', 'Mar', 'Abr', 'May', 'Jun', 'Jul', 'Ago', 'Sep', 'Oct', 'Nov', 'Dic'],
    dayNames: ['Domingo', 'Lunes', 'Martes', 'Miércoles', 'Jueves', 'Viernes', 'Sábado'],
    dayNamesShort: ['Dom', 'Lun', 'Mar', 'Mié', 'Jue', 'Vie', 'Sab'],
    dayNamesMin: ['D', 'L', 'M', 'M', 'J', 'V', 'S'],
    weekHeader: 'Semana',
    firstDay: 1,
    isRTL: false,
    showMonthAfterYear: false,
    yearSuffix: '',
    timeOnlyTitle: 'Sólo hora',
    timeText: 'Tiempo',
    hourText: 'Hora',
    minuteText: 'Minuto',
    secondText: 'Segundo',
    currentText: 'Fecha actual',
    ampm: false,
    month: 'Mes',
    week: 'Semana',
    day: 'Día',
    allDayText: 'Todo el día'
};

//function socketListener(message, channel, event) { 
//    // Analiza el mensaje para determinar qué tipo de notificación es
//    if (message === 'nuevo_mensaje') {
//        $("#txtpushmessage").text('Nuevo mensaje recibido');
//        PF("bar").show();
//        updateNotificationCount();               
//    }else if (message === 'nuevo_pedido') {
//        $("#txtpushmessage").text('Nuevo pedido recibido');
//        PF("bar").show();
//        updateNotificationCount();               
//    }else if (message === 'PAGO_POINT_COMPLETADO') {
//        // Ejecuta el remoteCommand sin activar la pantalla de carga global
//        if (typeof fnEstadoTerminalMP === 'function') {
//            fnEstadoTerminalMP();
//        }
//    }else{
//        $("#txtpushmessage").text(message);
//        PF("bar").show();
//    }    
//}

function socketListener(message, channel, event) {
    // Mapeo de mensajes específicos a sus textos correspondientes
    const mensajes = {
        'nuevo_mensaje': 'Nuevo mensaje recibido',
        'nuevo_pedido': 'Nuevo pedido recibido'
    };

    if (message === 'PAGO_POINT_COMPLETADO') {
        // Ejecuta el remoteCommand sin mostrar alerta
        if (typeof fnEstadoTerminalMP === 'function') {
            fnEstadoTerminalMP();
        }
        return;
    }

    // Determina el texto a mostrar (si existe en el mapa o el mensaje original)
    // El texto puede venir de otro usuario: se escapa antes de ponerlo en HTML
    const escapar = (t) => String(t).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;').replace(/'/g, '&#39;');
    const textoNotificacion = escapar(mensajes[message] || message);

    // Dispara la notificación con SweetAlert2
    Swal.fire({
        icon: 'info',
        title: '<span style="font-size: 1.35em !important; font-weight: 800; color: #ffffff;">🔔 ¡NUEVO AVISO!</span>',
        html: `<div style="font-size: 1.15em !important; font-weight: 500; color: #e2e8f0; line-height: 1.4; margin-top: 6px;">
             ${textoNotificacion}
           </div>`,
        toast: true,
        position: 'top-end',
        showConfirmButton: false,
        timer: 5000,
        timerProgressBar: true,
        background: '#1e1e2e',
        iconColor: '#38bdf8',
        width: '420px', // Ancho fijo amplio para evitar saltos de línea innecesarios
        didOpen: (toast) => {
            toast.style.borderLeft = '6px solid #38bdf8';
            toast.style.boxShadow = '0 10px 25px rgba(0,0,0,0.5)';
            toast.style.borderRadius = '10px';
            toast.style.padding = '16px 20px'; // Padding uniforme y cómodo

            const progressBar = toast.querySelector('.swal2-timer-progress-bar');
            if (progressBar) {
                progressBar.style.backgroundColor = '#38bdf8';
            }
        }
    });

    // Mantiene la actualización del contador
    if (typeof updateNotificationCount === 'function') {
        updateNotificationCount();
    }
}