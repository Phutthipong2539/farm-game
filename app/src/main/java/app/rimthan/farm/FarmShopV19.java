package app.rimthan.farm;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.InputType;
import android.widget.EditText;
import android.view.WindowManager;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/** Native shop dialogs. The caller supplies the current server quote and submits the purchase. */
final class FarmShopV19 {
    interface Prices { int baht(String id); }
    interface Buy { void submit(String id, int quantity, int quotedPrice); }
    private FarmShopV19() {}

    static void open(Activity activity, Prices prices, Buy buy) {
        LinkedHashMap<String, List<FarmCatalogV19.Item>> groups = new LinkedHashMap<>();
        for (FarmCatalogV19.Item item : FarmCatalogV19.ITEMS) {
            groups.computeIfAbsent(item.category, key -> new ArrayList<>()).add(item);
        }
        String[] names = groups.keySet().toArray(new String[0]);
        new AlertDialog.Builder(activity).setTitle("ร้านค้า · เลือกหมวด")
            .setItems(names, (d, index) -> items(activity, names[index], groups.get(names[index]), prices, buy))
            .setNegativeButton("ปิด", null).show();
    }

    private static void items(Activity activity, String name, List<FarmCatalogV19.Item> items, Prices prices, Buy buy) {
        String[] rows = new String[items.size()];
        for (int i = 0; i < rows.length; i++) {
            FarmCatalogV19.Item item = items.get(i);
            int price = prices.baht(item.id);
            rows[i] = item.name + " · " + (price < 0 ? "ยังไม่มีราคา" : price + " บาท / " + item.unit);
        }
        new AlertDialog.Builder(activity).setTitle(name)
            .setItems(rows, (d, i) -> {
                FarmCatalogV19.Item item = items.get(i);
                int price = prices.baht(item.id);
                if (price >= 0) quantity(activity, item, price, buy);
            }).setNegativeButton("กลับ", (d, w) -> open(activity, prices, buy)).show();
    }

    private static void quantity(Activity activity, FarmCatalogV19.Item item, int price, Buy buy) {
        EditText input = new EditText(activity);
        input.setHint("จำนวน " + item.unit);
        input.setContentDescription("จำนวน " + item.unit);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setSingleLine(true);
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle("ซื้อ " + item.name)
            .setMessage(price + " บาท / " + item.unit).setView(input)
            .setNegativeButton("ยกเลิก", null).setPositiveButton("ดูราคารวม", null).create();
        input.requestFocus();
        dialog.show();
        if (dialog.getWindow() != null) dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            int quantity;
            try { quantity = Integer.parseInt(input.getText().toString().trim()); }
            catch (NumberFormatException ignored) { input.setError("กรอกจำนวนเต็มบวก"); return; }
            if (quantity < 1 || (long) quantity * item.unitsPerPurchase > Integer.MAX_VALUE) {
                input.setError("จำนวนอยู่นอกช่วงที่รองรับ"); return;
            }
            long total = (long) quantity * price;
            dialog.dismiss();
            new AlertDialog.Builder(activity).setTitle("ยืนยันซื้อ " + item.name)
                .setMessage(quantity + " × " + item.unit + " · รวม " + total + " บาทในเกม")
                .setNegativeButton("ยกเลิก", null)
                .setPositiveButton("ซื้อ", (d, w) -> buy.submit(item.id, quantity, price)).show();
        });
    }
}
