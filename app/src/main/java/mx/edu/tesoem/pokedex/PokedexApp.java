package mx.edu.tesoem.pokedex;

import android.app.Application;

import com.google.android.material.color.DynamicColors;

/** Activa Material You (color dinámico) en todas las Activities de la app. */
public class PokedexApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        DynamicColors.applyToActivitiesIfAvailable(this);
    }
}
