package id.tipis.app;

import android.app.Activity;
import android.content.Intent;

import com.google.android.material.bottomnavigation.BottomNavigationView;

/** Navigasi tab Foto / Alat / Riwayat tanpa menumpuk activity. */
public final class Nav {

    private Nav() {
    }

    public static void setup(Activity activity, int selectedItem) {
        BottomNavigationView nav = activity.findViewById(R.id.bottomNav);
        if (nav == null) {
            return;
        }
        nav.setSelectedItemId(selectedItem);
        nav.setOnItemSelectedListener(item -> {
            open(activity, item.getItemId());
            return true;
        });
    }

    private static void open(Activity activity, int itemId) {
        Class<?> target;
        if (itemId == R.id.navTools) {
            target = PdfToolsActivity.class;
        } else if (itemId == R.id.navHistory) {
            target = HistoryActivity.class;
        } else {
            target = MainActivity.class;
        }

        if (activity.getClass() == target) {
            return;
        }

        Intent intent = new Intent(activity, target);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        activity.startActivity(intent);
        activity.overridePendingTransition(0, 0);
        if (!(activity instanceof MainActivity)) {
            activity.finish();
        }
    }
}
