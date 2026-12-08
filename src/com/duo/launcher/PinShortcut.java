package com.duo.launcher;

import android.app.Activity;
import android.content.pm.LauncherApps;
import android.os.Bundle;
import android.widget.Toast;

/**
 * Android asks the home screen app to confirm "Add to home screen" from another app (Winlator, DroidDeck, a browser).
 * Shortcuts are taken straight away and land in the Shortcuts folder; widgets are not supported and are declined.
 */
public final class PinShortcut extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        I18n.set(getSharedPreferences("duo", MODE_PRIVATE).getString("lang", I18n.systemDefault()));   // may run before the launcher has
        try {
            LauncherApps la = getSystemService(LauncherApps.class);
            LauncherApps.PinItemRequest r = la == null ? null : la.getPinItemRequest(getIntent());
            if (r != null && r.isValid() && r.getRequestType() == LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT && r.accept()) {
                CharSequence name = r.getShortcutInfo() != null ? r.getShortcutInfo().getShortLabel() : null;
                Toast.makeText(this, I18n.f(I18n.S.SHORTCUT_ADDED, name == null ? "" : name), Toast.LENGTH_SHORT).show();
            }
        } catch (RuntimeException ignored) {
        }
        finish();
    }
}
