package com.greensqa.mibanco.atm.screens.ios;

import com.greensqa.mibanco.atm.screens.MenuCompartirScreen;
import org.openqa.selenium.By;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TimeoutException;
import org.w3c.dom.Element;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

/**
 * Hoja de compartir de iOS (UIActivityViewController), observada el 10/12/2026 en BrowserStack (iPhone 15, iOS 17,
 * en ingles). Su encabezado es la NavigationBar "UIActivityContentView" con un Other "comprobante-N, PNG Image · 49 KB"
 * (nombre del archivo y tipo de contenido) y el boton "Close"; debajo vienen las apps y las acciones del dispositivo.
 * <p>
 * Equivalencias con Android: {@link #vistaPrevia()} = nombre del archivo ("comprobante-N") y {@link #encabezado()} =
 * tipo y tamano ("PNG Image · 49 KB").
 */
public class MenuCompartirIOS extends PantallaIOS implements MenuCompartirScreen {

    private static final String BARRA = "UIActivityContentView";
    private static final By HOJA = predicado("type == 'XCUIElementTypeNavigationBar' AND name == '" + BARRA + "'");
    private static final By CERRAR = By.xpath("//XCUIElementTypeNavigationBar[@name='" + BARRA + "']//XCUIElementTypeButton[@name='Close']");
    /** Separador entre el nombre del archivo y su tipo en el nombre accesible del encabezado. */
    private static final String SEPARADOR = ", ";
    private static final int MARGEN_PUNTOS = 8;

    @Override
    public boolean estaVisible(Duration espera) {
        return visibleEn(HOJA, espera);
    }

    @Override
    public boolean estaVisible() {
        return presente(HOJA);
    }

    @Override
    public String encabezado() {
        return partes().map(p -> p[1]).orElse("");
    }

    @Override
    public String vistaPrevia() {
        return partes().map(p -> p[0]).orElse("");
    }

    /** Recorte hasta el final de la barra del encabezado: no muestra las apps ni las acciones del dispositivo. */
    @Override
    public byte[] capturaVistaPrevia() {
        try {
            org.openqa.selenium.Rectangle barra = esperarVisible(HOJA).getRect();
            BufferedImage pantalla = ImageIO.read(new ByteArrayInputStream(driver().getScreenshotAs(OutputType.BYTES)));
            double escala = (double) pantalla.getWidth() / pantalla().width;
            int fin = (int) Math.round((barra.y + barra.height + MARGEN_PUNTOS) * escala);
            BufferedImage recorte = pantalla.getSubimage(0, 0, pantalla.getWidth(), Math.min(fin, pantalla.getHeight()));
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
        tocar(CERRAR);
        try {
            esperar(espera()).until(d -> d.findElements(HOJA).isEmpty());
        } catch (TimeoutException e) {
            // Si sigue abierta, quien llama lo detecta al verificar la pantalla de la app
        }
    }

    /** {nombre del archivo, tipo de contenido} del encabezado de la hoja. */
    private Optional<String[]> partes() {
        Element raiz = documento(driver().getPageSource()).getDocumentElement();
        Optional<Element> barra = descendientes(raiz).stream()
                .filter(e -> "NavigationBar".equals(tipo(e)) && BARRA.equals(nombre(e))).findFirst();
        List<String> nombres = barra.map(b -> descendientes(b).stream().filter(e -> "Other".equals(tipo(e)))
                .map(PantallaIOS::nombre).filter(n -> !n.isEmpty()).toList()).orElse(List.of());
        Optional<String[]> combinado = nombres.stream().filter(n -> n.contains(SEPARADOR)).findFirst().map(n -> {
            int i = n.lastIndexOf(SEPARADOR);
            return new String[]{n.substring(0, i).trim(), n.substring(i + SEPARADOR.length()).trim()};
        });
        if (combinado.isPresent() || nombres.size() < 2) {
            return combinado;
        }
        return Optional.of(new String[]{nombres.get(0), nombres.get(1)});
    }
}
