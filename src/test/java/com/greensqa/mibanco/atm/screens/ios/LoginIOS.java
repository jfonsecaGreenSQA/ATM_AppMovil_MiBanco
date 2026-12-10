package com.greensqa.mibanco.atm.screens.ios;

import com.greensqa.mibanco.atm.data.TipoDocumento;
import com.greensqa.mibanco.atm.screens.LoginScreen;
import org.openqa.selenium.By;
import org.openqa.selenium.Rectangle;
import org.openqa.selenium.WebElement;
import org.w3c.dom.Element;

import java.time.Duration;
import java.util.Optional;

/**
 * Formulario de login (Keycloak). Observado el 07/12/2026 en BrowserStack (iPhone 15, iOS 17, app 1.0.10):
 * <ul>
 *   <li>Los campos no tienen nombre accesible: numero = unico TextField, clave = unico SecureTextField.</li>
 *   <li>El select "Tipo de documento" es un Other sin nombre cuyo value es la opcion elegida; esta 72 puntos por encima
 *       del centro del campo de numero. Al tocarlo iOS muestra una lista con un boton por opcion.</li>
 * </ul>
 * Test IDs solicitados a Desarrollo: login_tipo_documento_select, login_numero_documento_input, login_clave_input.
 */
public class LoginIOS extends PantallaIOS implements LoginScreen {

    private static final By FORMULARIO = texto("Ingresa tus datos para continuar");
    private static final By TITULO = texto("¡Te damos la bienvenida!");
    private static final By OLVIDE_MI_CLAVE = texto("¿Olvidaste tu contraseña?");
    private static final By NUMERO_DOCUMENTO = By.className("XCUIElementTypeTextField");
    private static final By CLAVE = By.className("XCUIElementTypeSecureTextField");
    private static final By INGRESAR = boton("Ingresar");
    /** Verificacion inmediata y liviana: todos los avisos de la app tienen el boton "Entiendo". */
    private static final By AVISO = boton("Entiendo");
    /** Distancia vertical entre el centro del select y el del campo de numero (56 pt de alto + 16 pt de separacion). */
    private static final int SELECT_SOBRE_NUMERO = 72;

    @Override
    public void esperarVisible() {
        esperarVisible(FORMULARIO);
    }

    @Override
    public boolean estaVisible(Duration espera) {
        return visibleEn(FORMULARIO, espera);
    }

    @Override
    public boolean olvideMiClaveVisible(Duration espera) {
        return visibleEn(OLVIDE_MI_CLAVE, espera);
    }

    @Override
    public void olvideMiClave() {
        tocar(OLVIDE_MI_CLAVE);
    }

    @Override
    public void seleccionarTipoDocumento(TipoDocumento tipo) {
        Rectangle numero = esperarVisible(NUMERO_DOCUMENTO).getRect();
        tocar(numero.x + numero.width / 2, numero.y + numero.height / 2 - SELECT_SOBRE_NUMERO);
        tocar(esperarVisible(boton(tipo.textoEnApp())));
        esperar(espera()).until(d -> tipo.textoEnApp().equals(tipoDocumentoSeleccionado()));
    }

    /** Value del select: el Other accesible que esta justo encima del campo de numero, con su mismo ancho. */
    @Override
    public String tipoDocumentoSeleccionado() {
        Rectangle numero = esperarVisible(NUMERO_DOCUMENTO).getRect();
        Element raiz = documento(driver().getPageSource()).getDocumentElement();
        Optional<Element> select = descendientes(raiz).stream()
                .filter(e -> "Other".equals(tipo(e)) && "true".equals(e.getAttribute("accessible")))
                .filter(e -> entero(e, "width") == numero.width && entero(e, "x") == numero.x)
                .filter(e -> Math.abs(entero(e, "y") + entero(e, "height") / 2
                        - (numero.y + numero.height / 2 - SELECT_SOBRE_NUMERO)) <= 12)
                .findFirst();
        return select.map(e -> e.getAttribute("value").trim()).orElse("");
    }

    @Override
    public void ingresarNumeroDocumento(String numero) {
        escribir(esperarVisible(NUMERO_DOCUMENTO), numero);
        cerrarTecladoTocando(TITULO);
    }

    @Override
    public void ingresarClave(String clave) {
        WebElement campo = esperarVisible(CLAVE);
        escribir(campo, clave);
        cerrarTecladoTocando(TITULO);
    }

    @Override
    public void ingresar() {
        tocar(INGRESAR);
    }

    @Override
    public boolean hayAviso() {
        return presente(AVISO);
    }

    @Override
    public String textoAviso() {
        return aviso().map(PantallaIOS::textoAviso).orElse("");
    }
}
