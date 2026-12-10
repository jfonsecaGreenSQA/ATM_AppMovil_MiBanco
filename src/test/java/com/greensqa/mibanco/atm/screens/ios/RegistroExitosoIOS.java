package com.greensqa.mibanco.atm.screens.ios;

import com.greensqa.mibanco.atm.screens.RegistroExitosoScreen;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

import java.util.List;

/**
 * Confirmacion final del registro ("¡Registro exitoso!" con la opcion "Ingresar", como en Android). En iOS se ubica por
 * sus textos: aun no se habia visto en BrowserStack al escribir este Page Object (la exploracion se detuvo antes de
 * crear la clave para no consumir el registro del cliente).
 */
public class RegistroExitosoIOS extends PantallaIOS implements RegistroExitosoScreen {

    private static final By TITULO = textoQueEmpieza("¡Registro exitoso");
    private static final By INGRESAR = predicado("name == 'Ingresar' AND type IN {'XCUIElementTypeButton','XCUIElementTypeLink'}");

    @Override
    public boolean estaVisible() {
        return presente(TITULO);
    }

    @Override
    public String titulo() {
        List<WebElement> t = driver().findElements(TITULO);
        return t.isEmpty() ? "" : t.get(0).getAttribute("name").trim();
    }

    @Override
    public boolean opcionIngresarVisible() {
        return presente(INGRESAR);
    }
}
