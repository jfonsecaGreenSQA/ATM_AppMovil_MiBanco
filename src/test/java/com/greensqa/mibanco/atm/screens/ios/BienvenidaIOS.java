package com.greensqa.mibanco.atm.screens.ios;

import com.greensqa.mibanco.atm.screens.BienvenidaScreen;
import org.openqa.selenium.By;

import java.time.Duration;

/** Bienvenida "Te damos la bienvenida". Observada el 07/12/2026 en BrowserStack (iPhone 15, iOS 17, app 1.0.10). */
public class BienvenidaIOS extends PantallaIOS implements BienvenidaScreen {

    // El titulo se parte en dos textos: "Te damos la" y "bienvenida"
    private static final By TITULO = texto("Te damos la");
    // Enlaces: el Link no es accesible, su texto si
    private static final By REGISTRARME = texto("Registrarme");
    private static final By INICIAR_SESION = texto("Iniciar sesión");

    @Override
    public boolean estaVisible(Duration espera) {
        return visibleEn(TITULO, espera) && visibleEn(REGISTRARME, Duration.ofSeconds(5));
    }

    @Override
    public void iniciarRegistro() {
        tocar(REGISTRARME);
    }

    @Override
    public void iniciarSesion() {
        tocar(INICIAR_SESION);
    }
}
