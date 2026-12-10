package com.greensqa.mibanco.atm.screens.ios;

import com.greensqa.mibanco.atm.screens.DetalleTransaccionScreen;
import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.FluentWait;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

/**
 * Detalle (comprobante) de una transaccion, observado el 10/12/2026 en BrowserStack (iPhone 15, iOS 17, app 1.0.10).
 * Orden de los textos: "Detalle", etiqueta del monto ("MONTO RECIBIDO"), monto, fecha ("01. Dic. 2026 - 01:48 a.m."),
 * "Comprobante N°" y su numero, "Descripción" y su texto; abajo los botones "Compartir" y "Descargar".
 * <p>
 * Mientras la app genera la imagen para compartir, el boton se llama "Compartir, en curso Compartir". Tras descargar,
 * la app muestra menos de dos segundos el aviso "Tu comprobante se descargó correctamente.".
 */
public class DetalleTransaccionIOS extends PantallaIOS implements DetalleTransaccionScreen {

    private static final String TITULO = "Detalle";
    private static final String COMPROBANTE = "Comprobante N°";
    private static final String DESCRIPCION = "Descripción";
    private static final By COMPROBANTE_ETIQUETA = texto(COMPROBANTE);
    private static final By VOLVER = boton("Volver");
    private static final By COMPARTIR = predicado("type == 'XCUIElementTypeButton' AND name BEGINSWITH 'Compartir'");
    private static final By DESCARGAR = boton("Descargar");
    private static final By AVISO_DESCARGA = textoQueEmpieza("Tu comprobante se descarg");

    @Override
    public boolean estaVisible(Duration espera) {
        return visibleEn(COMPROBANTE_ETIQUETA, espera);
    }

    @Override
    public boolean estaVisible() {
        return presente(COMPROBANTE_ETIQUETA);
    }

    @Override
    public Datos datos() {
        esperarVisible(COMPROBANTE_ETIQUETA);
        List<String> t = textos(documento(driver().getPageSource()).getDocumentElement());
        return new Datos(DetalleCuentaIOS.despues(t, TITULO, 1), DetalleCuentaIOS.despues(t, TITULO, 2),
                DetalleCuentaIOS.despues(t, TITULO, 3), DetalleCuentaIOS.despues(t, COMPROBANTE, 1),
                DetalleCuentaIOS.despues(t, DESCRIPCION, 1), presente(COMPARTIR), presente(DESCARGAR));
    }

    @Override
    public void compartir() {
        tocar(COMPARTIR);
    }

    @Override
    public void descargar() {
        tocar(DESCARGAR);
    }

    /** El aviso dura poco: se consulta cada 200 ms y basta con que exista en el arbol. */
    @Override
    public Optional<String> avisoDescarga(Duration espera) {
        try {
            WebElement aviso = new FluentWait<>(driver()).withTimeout(espera).pollingEvery(Duration.ofMillis(200))
                    .until(d -> d.findElements(AVISO_DESCARGA).stream().findFirst().orElse(null));
            return Optional.of(aviso.getAttribute("name").trim());
        } catch (TimeoutException e) {
            return Optional.empty();
        }
    }

    @Override
    public void volver() {
        tocar(VOLVER);
    }
}
