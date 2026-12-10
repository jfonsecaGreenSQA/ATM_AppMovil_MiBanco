package com.greensqa.mibanco.atm.screens.ios;

import com.greensqa.mibanco.atm.screens.IndisponibilidadScreen;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.WebElement;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

/** Aviso "Validacion fallida. No es posible atender tu solicitud por este canal..." y paginas de error del servidor. */
public class IndisponibilidadIOS extends PantallaIOS implements IndisponibilidadScreen {

    private static final String TITULO_INDISPONIBILIDAD = "Validación fallida";
    private static final String TEXTO_INDISPONIBILIDAD = "No es posible atender tu solicitud por este canal";
    /** Verificacion rapida antes de leer el arbol completo (el aviso puede aparecer en cualquier paso). */
    private static final By INDICIO = predicado("type == 'XCUIElementTypeStaticText' AND (name BEGINSWITH '"
            + TITULO_INDISPONIBILIDAD + "' OR name CONTAINS '" + TEXTO_INDISPONIBILIDAD + "')");
    private static final By ENTIENDO = boton("Entiendo");
    private static final By ERROR_SERVIDOR = predicado("type == 'XCUIElementTypeStaticText' AND name MATCHES '^5[0-9][0-9] [A-Z].*'");

    @Override
    public Optional<String> avisoVisible() {
        try {
            if (!presente(INDICIO)) {
                return Optional.empty();
            }
            return aviso().filter(a -> a[0].startsWith(TITULO_INDISPONIBILIDAD) || a[1].contains(TEXTO_INDISPONIBILIDAD)
                    || a[0].contains(TEXTO_INDISPONIBILIDAD)).map(PantallaIOS::textoAviso);
        } catch (WebDriverException e) {
            // Sin sesion o pantalla cambiando: no se puede afirmar indisponibilidad
            return Optional.empty();
        }
    }

    @Override
    public Optional<String> errorDelServidor() {
        try {
            List<WebElement> e = driver().findElements(ERROR_SERVIDOR);
            return e.isEmpty() ? Optional.empty() : Optional.of("Error del servidor: " + e.get(0).getAttribute("name"));
        } catch (WebDriverException e) {
            return Optional.empty();
        }
    }

    @Override
    public void cerrarAviso() {
        tocar(ENTIENDO);
        esperar(espera()).until(d -> d.findElements(ENTIENDO).isEmpty());
        // El modal se cierra con una animacion
        esperar(Duration.ofSeconds(2)).until(d -> d.findElements(INDICIO).isEmpty());
    }
}
