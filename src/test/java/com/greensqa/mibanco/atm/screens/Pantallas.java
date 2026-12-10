package com.greensqa.mibanco.atm.screens;

import com.greensqa.mibanco.atm.config.Config;
import com.greensqa.mibanco.atm.screens.android.BandejaSmsAndroid;
import com.greensqa.mibanco.atm.screens.android.BienvenidaAndroid;
import com.greensqa.mibanco.atm.screens.android.ClaveCambiadaAndroid;
import com.greensqa.mibanco.atm.screens.android.CrearClaveAndroid;
import com.greensqa.mibanco.atm.screens.android.DetalleCuentaAndroid;
import com.greensqa.mibanco.atm.screens.android.DetalleTransaccionAndroid;
import com.greensqa.mibanco.atm.screens.android.DialogosSistemaAndroid;
import com.greensqa.mibanco.atm.screens.android.HomeAndroid;
import com.greensqa.mibanco.atm.screens.android.IndisponibilidadAndroid;
import com.greensqa.mibanco.atm.screens.android.LoginAndroid;
import com.greensqa.mibanco.atm.screens.android.MenuCompartirAndroid;
import com.greensqa.mibanco.atm.screens.android.MenuMasAndroid;
import com.greensqa.mibanco.atm.screens.android.OtpAndroid;
import com.greensqa.mibanco.atm.screens.android.RecuperarClaveAndroid;
import com.greensqa.mibanco.atm.screens.android.RegistroDocumentoAndroid;
import com.greensqa.mibanco.atm.screens.android.RegistroExitosoAndroid;

import com.greensqa.mibanco.atm.screens.ios.BienvenidaIOS;
import com.greensqa.mibanco.atm.screens.ios.CrearClaveIOS;
import com.greensqa.mibanco.atm.screens.ios.DetalleCuentaIOS;
import com.greensqa.mibanco.atm.screens.ios.DetalleTransaccionIOS;
import com.greensqa.mibanco.atm.screens.ios.DialogosSistemaIOS;
import com.greensqa.mibanco.atm.screens.ios.HomeIOS;
import com.greensqa.mibanco.atm.screens.ios.IndisponibilidadIOS;
import com.greensqa.mibanco.atm.screens.ios.LoginIOS;
import com.greensqa.mibanco.atm.screens.ios.MenuCompartirIOS;
import com.greensqa.mibanco.atm.screens.ios.MenuMasIOS;
import com.greensqa.mibanco.atm.screens.ios.OtpIOS;
import com.greensqa.mibanco.atm.screens.ios.RecuperarClaveIOS;
import com.greensqa.mibanco.atm.screens.ios.ClaveCambiadaIOS;
import com.greensqa.mibanco.atm.screens.ios.RegistroDocumentoIOS;
import com.greensqa.mibanco.atm.screens.ios.RegistroExitosoIOS;
import com.greensqa.mibanco.atm.driver.DriverManager;

import java.util.function.Supplier;

/** Unico punto donde se elige la implementacion por plataforma (propiedad "plataforma": android o ios). */
public final class Pantallas {

    private Pantallas() {
    }

    public static BienvenidaScreen bienvenida() {
        return plataforma(BienvenidaAndroid::new, BienvenidaIOS::new);
    }

    public static RegistroDocumentoScreen registroDocumento() {
        return plataforma(RegistroDocumentoAndroid::new, RegistroDocumentoIOS::new);
    }

    public static OtpScreen otp() {
        return plataforma(OtpAndroid::new, OtpIOS::new);
    }

    public static CrearClaveScreen crearClave() {
        return plataforma(CrearClaveAndroid::new, CrearClaveIOS::new);
    }

    public static RegistroExitosoScreen registroExitoso() {
        return plataforma(RegistroExitosoAndroid::new, RegistroExitosoIOS::new);
    }

    public static DialogosSistemaScreen dialogosSistema() {
        return plataforma(DialogosSistemaAndroid::new, DialogosSistemaIOS::new);
    }

    public static IndisponibilidadScreen indisponibilidad() {
        return plataforma(IndisponibilidadAndroid::new, IndisponibilidadIOS::new);
    }

    public static LoginScreen login() {
        return plataforma(LoginAndroid::new, LoginIOS::new);
    }

    public static HomeScreen home() {
        return plataforma(HomeAndroid::new, HomeIOS::new);
    }

    public static DetalleCuentaScreen detalleCuenta() {
        return plataforma(DetalleCuentaAndroid::new, DetalleCuentaIOS::new);
    }

    public static DetalleTransaccionScreen detalleTransaccion() {
        return plataforma(DetalleTransaccionAndroid::new, DetalleTransaccionIOS::new);
    }

    public static MenuCompartirScreen menuCompartir() {
        return plataforma(MenuCompartirAndroid::new, MenuCompartirIOS::new);
    }

    public static MenuMasScreen menuMas() {
        return plataforma(MenuMasAndroid::new, MenuMasIOS::new);
    }

    public static BandejaSmsScreen bandejaSms() {
        return plataforma(BandejaSmsAndroid::new, null);
    }

    public static RecuperarClaveScreen recuperarClave() {
        return plataforma(RecuperarClaveAndroid::new, RecuperarClaveIOS::new);
    }

    public static ClaveCambiadaScreen claveCambiada() {
        return plataforma(ClaveCambiadaAndroid::new, ClaveCambiadaIOS::new);
    }

    /**
     * @param ios null mientras la pantalla no tenga Page Object de iOS: la iteracion falla con un mensaje claro (el motor
     *            de reglas ya rechaza en iOS los casos que la usan, ver CasoPrueba.disponibleEnIOS)
     */
    private static <T> T plataforma(Supplier<T> android, Supplier<T> ios) {
        String plataforma = Config.get("plataforma");
        if ("android".equalsIgnoreCase(plataforma)) {
            return android.get();
        }
        if (DriverManager.esIOS()) {
            if (ios == null) {
                throw new UnsupportedOperationException("Pantalla aun sin Page Object de iOS (" + android.get().getClass().getSimpleName()
                        .replace("Android", "") + ")");
            }
            return ios.get();
        }
        throw new UnsupportedOperationException("Plataforma sin Page Objects: " + plataforma);
    }
}
