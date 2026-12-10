package com.greensqa.mibanco.atm.screens.ios;

import com.greensqa.mibanco.atm.data.TipoDocumento;
import com.greensqa.mibanco.atm.screens.RegistroDocumentoScreen;
import org.openqa.selenium.By;

/**
 * Formulario "Ahora, tu número de documento" del registro, observado el 10/12/2026 en BrowserStack (iPhone 15, iOS 17,
 * app 1.0.10). Igual que el login: el numero es el unico TextField y el select "Tipo de documento" esta 72 puntos por
 * encima. Los avisos tienen el boton "Entiendo" y el boton "Cerrar" (p. ej. "No fue posible continuar con el proceso").
 */
public class RegistroDocumentoIOS extends PantallaIOS implements RegistroDocumentoScreen {

    private static final String TITULO_TEXTO = "Ahora, tu número de documento";
    private static final By TITULO = texto(TITULO_TEXTO);
    private static final By NUMERO_DOCUMENTO = By.className("XCUIElementTypeTextField");
    private static final By CONTINUAR = boton("Continuar");
    private static final By ENTIENDO = boton("Entiendo");
    private static final String TITULO_YA_REGISTRADO = "Ya eres cliente del banco";

    @Override
    public void esperarVisible() {
        esperarVisible(TITULO);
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
    public boolean avisoIndicaDocumentoRegistrado() {
        return aviso().map(a -> a[0].startsWith(TITULO_YA_REGISTRADO)).orElse(false);
    }

    @Override
    public String textoAviso() {
        return aviso().map(PantallaIOS::textoAviso).orElse("");
    }

    @Override
    public void cerrarAviso() {
        tocar(ENTIENDO);
    }
}
