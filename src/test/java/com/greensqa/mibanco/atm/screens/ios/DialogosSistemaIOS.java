package com.greensqa.mibanco.atm.screens.ios;

import com.greensqa.mibanco.atm.screens.DialogosSistemaScreen;
import org.openqa.selenium.By;

/**
 * Dialogos de iOS que interrumpen el flujo. La sesion acepta sola las alertas de permisos (autoAcceptAlerts); queda
 * la hoja de iCloud Keychain "¿Guardar contraseña?" que aparece al crear o cambiar la clave.
 */
public class DialogosSistemaIOS extends PantallaIOS implements DialogosSistemaScreen {

    private static final By NO_GUARDAR = predicado("type == 'XCUIElementTypeButton' AND (name == 'Ahora no' OR name == 'Not Now')");

    @Override
    public boolean descartarGuardarClaveSiAparece() {
        if (presente(NO_GUARDAR)) {
            tocar(driver().findElement(NO_GUARDAR));
            return true;
        }
        return false;
    }
}
