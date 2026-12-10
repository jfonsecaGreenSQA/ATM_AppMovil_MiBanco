package com.greensqa.mibanco.atm.screens.ios;

import com.greensqa.mibanco.atm.data.TipoDocumento;
import com.greensqa.mibanco.atm.screens.RecuperarClaveScreen;
import org.openqa.selenium.By;

import java.time.Duration;

/**
 * Recuperacion de clave, paso del documento. Observado el 10/12/2026 en BrowserStack (iPhone 15, iOS 17, app 1.0.10):
 * igual que el login y el registro, el numero es el unico TextField y el select "Tipo de documento" esta 72 puntos por
 * encima. Los avisos de la app tienen el boton "Entiendo".
 */
public class RecuperarClaveIOS extends PantallaIOS implements RecuperarClaveScreen {

    private static final By TITULO = texto("Ingresa los siguientes datos para recuperar tu clave");
    private static final By NUMERO_DOCUMENTO = By.className("XCUIElementTypeTextField");
    private static final By CONTINUAR = boton("Continuar");
    private static final By ENTIENDO = boton("Entiendo");

    @Override
    public boolean estaVisible(Duration espera) {
        return visibleEn(TITULO, espera) && visibleEn(NUMERO_DOCUMENTO, Duration.ofSeconds(5));
    }

    @Override
    public void seleccionarTipoDocumento(TipoDocumento tipo) {
        seleccionarTipoDocumento(NUMERO_DOCUMENTO, tipo.textoEnApp());
    }

    @Override
    public String tipoDocumentoSeleccionado() {
        return tipoDocumentoSobre(NUMERO_DOCUMENTO);
    }

    @Override
    public void ingresarNumeroDocumento(String numero) {
        escribir(esperarVisible(NUMERO_DOCUMENTO), numero);
        cerrarTecladoTocando(TITULO);
    }

    @Override
    public void continuar() {
        tocar(CONTINUAR);
    }

    @Override
    public boolean hayAviso() {
        return presente(ENTIENDO);
    }

    @Override
    public String textoAviso() {
        return aviso().map(PantallaIOS::textoAviso).orElse("");
    }
}
