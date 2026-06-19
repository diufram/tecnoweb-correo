package com.tecnoweb.correo.modules.pagos;

public class PagoCallbackController {

    private final PagoCallbackService pagoCallbackService;

    public PagoCallbackController() {
        this.pagoCallbackService = new PagoCallbackService();
    }

    public PagoCallbackService.CallbackResult procesar(String body) {
        return pagoCallbackService.procesar(body);
    }
}
