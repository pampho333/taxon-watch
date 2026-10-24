package org.traveler.therawatch;
import android.app.Application;

/** Initializes localization for both activities and background jobs. */
public final class TaxonApp extends Application {
 @Override public void onCreate(){super.onCreate();L.init(this);}
}
