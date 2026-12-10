package com.greensqa.mibanco.atm.screens.ios;

import com.greensqa.mibanco.atm.screens.OtpScreen;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

import java.util.List;

/**
 * Hoja "Queremos validar que eres tú" (dialogo web), observada el 10/12/2026 en BrowserStack (iPhone 15, iOS 17, app
 * 1.0.10). El codigo es un unico TextField "Código de verificación" (la app lo dibuja como seis casillas). El teclado
 * numerico tapa el boton "Validar": hay que cerrarlo con "Done" antes de tocarlo.
 */
public class OtpIOS extends PantallaIOS implements OtpScreen {

    private static final By TITULO = texto("Queremos validar que eres tú");
    /** Unico TextField de la hoja; su nombre ("Código de verificación") solo aparece con el foco. */
    private static final By CODIGO = By.className("XCUIElementTypeTextField");
    private static final By VALIDAR = boton("Validar");
    /** Error del codigo, p. ej. "El código ingresado no es válido". */
    private static final By ERROR = predicado("type == 'XCUIElementTypeStaticText' AND "
            + "(name CONTAINS 'no es válido' OR name CONTAINS 'inválido' OR name CONTAINS 'incorrecto')");

    @Override
    public boolean estaVisible() {
        return presente(TITULO);
    }

    @Override
    public void ingresarCodigo(String codigo) {
        escribir(esperarVisible(CODIGO), codigo);
        cerrarTecladoConDone();
    }

    @Override
    public void validar() {
        cerrarTecladoConDone();
        tocar(VALIDAR);
    }

    @Override
    public String error() {
        List<WebElement> e = driver().findElements(ERROR);
        return e.isEmpty() ? "" : e.get(0).getAttribute("name").trim();
    }
}
