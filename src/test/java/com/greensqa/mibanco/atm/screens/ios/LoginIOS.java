package com.greensqa.mibanco.atm.screens.ios;

import com.greensqa.mibanco.atm.data.TipoDocumento;
import com.greensqa.mibanco.atm.screens.LoginScreen;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

import java.time.Duration;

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
