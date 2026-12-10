package com.greensqa.mibanco.atm.hooks;

import com.greensqa.mibanco.atm.config.Config;
import com.greensqa.mibanco.atm.context.ContextoIteracion;
import com.greensqa.mibanco.atm.control.Iteracion;
import com.greensqa.mibanco.atm.data.PoolClientes;
import com.greensqa.mibanco.atm.driver.BrowserStack;
import com.greensqa.mibanco.atm.driver.DriverManager;
import com.greensqa.mibanco.atm.evidence.Evidencias;
import com.greensqa.mibanco.atm.screens.IndisponibilidadScreen;
import com.greensqa.mibanco.atm.screens.Pantallas;
import io.cucumber.java.After;
import io.cucumber.java.AfterStep;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;

import java.util.Map;
import java.util.Optional;

/**
 * Ciclo de vida de cada iteracion: sesion de Appium, video, evidencia por paso y logs.
 * Vigila en cada paso el aviso de indisponibilidad del sistema (o la pagina de error 5xx del servidor): las acciones que llaman al backend ya lo reintentan
 * (business.ReintentoIndisponibilidad); si sigue en pantalla al terminar un paso, guarda evidencia y la iteracion
 * queda FALLIDA por indisponibilidad (los pasos siguientes no se ejecutan).
 */
public class Hooks {

    @Before
    public void antesDeLaIteracion() {
        Iteracion it = ContextoIteracion.actual();
        Evidencias.reiniciarConsecutivo();
        DriverManager.iniciar(it.idPrueba() + " - " + (it.caso() == null ? it.fila().caso() : it.caso().textoCatalogo()));
        registrarInfoDispositivo();
        Evidencias.limpiarLogcat(DriverManager.udid());
        Evidencias.iniciarVideo();
        Evidencias.texto("Datos de la iteracion", it.resumenEnmascarado());
        Evidencias.captura("Estado inicial del dispositivo");
    }

    @AfterStep
    public void despuesDeCadaPaso() {
        String paso = ContextoIteracion.pasoActual();
        Evidencias.captura(paso);
        Evidencias.codigoFuente(paso);
        Optional<String> aviso = detectarIndisponibilidad();
        if (aviso.isPresent()) {
            throw new IndisponibilidadSistemaException(aviso.get());
        }
    }

    @After
    public void despuesDeLaIteracion(Scenario escenario) {
        Iteracion it = ContextoIteracion.actual();
        String sesionBrowserStack = DriverManager.activo() && DriverManager.enBrowserStack() ? DriverManager.idSesion() : null;
        try {
            if (DriverManager.activo()) {
                // Un paso pudo fallar por el aviso (p. ej. una espera que no se cumplio): se reclasifica
                if (escenario.isFailed() && ContextoIteracion.indisponibilidad() == null) {
                    detectarIndisponibilidad();
                }
                Evidencias.captura(escenario.isFailed() ? "Estado final - FALLA" : "Estado final");
                Evidencias.codigoFuente("Estado final");
                Evidencias.detenerVideo();
                Evidencias.logcat(DriverManager.udid());
                Evidencias.logServidorAppium();
                cerrarSesionBrowserStack(it, escenario);
            }
        } finally {
            liberarDocumentoReservado(it);
            DriverManager.cerrar();
        }
        // El video de BrowserStack se completa al cerrar la sesion
        Evidencias.archivosBrowserStack(sesionBrowserStack);
    }

    /** BrowserStack: deja el resultado en el dashboard y los enlaces de la sesion en la evidencia. */
    private void cerrarSesionBrowserStack(Iteracion it, Scenario escenario) {
        if (!DriverManager.enBrowserStack()) {
            return;
        }
        try {
            BrowserStack.marcarResultado(!escenario.isFailed(), it.idPrueba() + (escenario.isFailed()
                    ? " fallo en: " + ContextoIteracion.pasoFallido() : " exitosa"));
        } catch (RuntimeException e) {
            System.err.println("[BROWSERSTACK] No se pudo marcar el resultado de la sesion: " + e.getMessage());
        }
        Evidencias.sesionBrowserStack();
    }

    private Optional<String> detectarIndisponibilidad() {
        if (!DriverManager.activo()) {
            return Optional.empty();
        }
        IndisponibilidadScreen indisponibilidad = Pantallas.indisponibilidad();
        Optional<String> aviso = indisponibilidad.avisoVisible().or(indisponibilidad::errorDelServidor);
        aviso.ifPresent(texto -> {
            ContextoIteracion.indisponibilidad(texto);
            Evidencias.captura("Indisponibilidad del sistema");
            Evidencias.texto("Indisponibilidad del sistema", "Paso: " + ContextoIteracion.pasoActual() + "\nAviso: " + texto);
        });
        return aviso;
    }

    private void liberarDocumentoReservado(Iteracion it) {
        if (!it.documentoReservado()) {
            return;
        }
        if (it.reservaDeRegistrado()) {
            // Recuperacion de clave: el cambio ya se envio y no se sabe que clave quedo. CLAVE conserva la anterior
            PoolClientes.get().actualizar(it.tipoDocumento(), it.numDocumento(), PoolClientes.Estado.FALLIDO, null,
                    it.caso().idAzure(), "Posible cambio de clave: iteracion " + it.idPrueba() + " fallo tras enviar la clave"
                            + " nueva, en: " + ContextoIteracion.pasoFallido() + ". Verificar manualmente cual clave quedo");
        } else if (ContextoIteracion.indisponibilidad() != null) {
            // El cliente no tuvo problema: vuelve a estar disponible para otra ejecucion
            PoolClientes.get().actualizar(it.tipoDocumento(), it.numDocumento(), PoolClientes.Estado.DISPONIBLE, null,
                    "", "Liberado: iteracion " + it.idPrueba() + " cancelada por indisponibilidad del sistema");
        } else {
            // EN_USO sin confirmar el registro: no se reutiliza automaticamente
            PoolClientes.get().actualizar(it.tipoDocumento(), it.numDocumento(), PoolClientes.Estado.FALLIDO, null,
                    it.caso().idAzure(), "Iteracion " + it.idPrueba() + " fallo en: " + ContextoIteracion.pasoFallido());
        }
        it.liberarDocumento();
    }

    private void registrarInfoDispositivo() {
        Map<String, String> info = ContextoIteracion.infoEjecucion();
        if (info.isEmpty()) {
            if (DriverManager.esIOS()) {
                info.put("Dispositivo", DriverManager.capacidad("deviceName") + " (BrowserStack)");
                info.put("Version.iOS", DriverManager.capacidad("platformVersion"));
                info.put("Version.App", Evidencias.versionApp(null, DriverManager.paquete()));
                return;
            }
            if (DriverManager.esAndroidBrowserStack()) {
                // En Android, BrowserStack devuelve en deviceName el serial del celular: se informa el modelo pedido
                info.put("Dispositivo", Config.get("browserstack.android.dispositivo") + " (BrowserStack)");
                info.put("Version.Android", DriverManager.capacidad("platformVersion"));
                info.put("Version.App", Evidencias.versionApp(null, DriverManager.paquete()));
                return;
            }
            info.put("Dispositivo", DriverManager.capacidad("deviceManufacturer") + " " + DriverManager.capacidad("deviceModel"));
            info.put("UDID", DriverManager.udid());
            info.put("Version.Android", DriverManager.capacidad("platformVersion"));
            info.put("Version.App", Evidencias.versionApp(DriverManager.udid(), DriverManager.paquete()));
        }
    }
}
