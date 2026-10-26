package com.greensqa.mibanco.atm.screens.android;

import com.greensqa.mibanco.atm.screens.MenuCompartirScreen;
import org.openqa.selenium.By;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.List;

/**
 * Hoja de compartir de Android, observada el 19/10/2026 en el S23 (Android 16, paquete com.android.intentresolver):
 * headline "1 imagen" y content_preview_text "Comprobante 000000000000". El 26/10/2026, con el dispositivo en ingles,
 * el headline fue "Sharing image". El paquete cambia segun la version de Android: se ubica por el final del resource-id.
 */
public class MenuCompartirAndroid extends PantallaAndroid implements MenuCompartirScreen {

    private static final By ENCABEZADO = uiSelector("new UiSelector().resourceIdMatches(\".*:id/headline\")");
    private static final By VISTA_PREVIA = uiSelector("new UiSelector().resourceIdMatches(\".*:id/content_preview_text\")");
    /** Encabezado y elementos de la vista previa (texto, imagen); debajo vienen los contactos y las apps. */
    private static final By ELEMENTOS_VISTA_PREVIA =
            uiSelector("new UiSelector().resourceIdMatches(\".*:id/(headline|content_preview.*)\")");
    private static final int MARGEN = 24;

    @Override
    public boolean estaVisible(Duration espera) {
        return visibleEn(VISTA_PREVIA, espera);
    }

    @Override
    public boolean estaVisible() {
        return presente(VISTA_PREVIA);
    }

    @Override
    public String encabezado() {
        return texto(ENCABEZADO);
    }

    @Override
    public String vistaPrevia() {
        return texto(VISTA_PREVIA);
    }

    /** El recorte va hasta el final del elemento de vista previa mas bajo (texto o imagen) mas un margen. */
    @Override
    public byte[] capturaVistaPrevia() {
        int fin = driver().findElements(ELEMENTOS_VISTA_PREVIA).stream().map(WebElement::getRect)
                .mapToInt(r -> r.getY() + r.getHeight()).max().orElse(0);
        if (fin <= 0) {
            return new byte[0];
        }
        try {
            BufferedImage pantalla = ImageIO.read(new ByteArrayInputStream(driver().getScreenshotAs(OutputType.BYTES)));
            BufferedImage recorte = pantalla.getSubimage(0, 0, pantalla.getWidth(), Math.min(fin + MARGEN, pantalla.getHeight()));
            ByteArrayOutputStream png = new ByteArrayOutputStream();
            ImageIO.write(recorte, "png", png);
            return png.toByteArray();
        } catch (IOException | RuntimeException e) {
            System.err.println("[EVIDENCIA] No se pudo recortar la captura del menu de compartir: " + e.getMessage());
            return new byte[0];
        }
    }

    @Override
    public void cancelar() {
        driver().navigate().back();
        try {
            new WebDriverWait(driver(), espera()).until(ExpectedConditions.invisibilityOfElementLocated(VISTA_PREVIA));
        } catch (TimeoutException e) {
            // Si sigue abierto, quien llama lo detecta al verificar la pantalla de la app
        }
    }

    private String texto(By by) {
        List<WebElement> e = driver().findElements(by);
        return e.isEmpty() ? "" : e.get(0).getText().trim();
    }
}
