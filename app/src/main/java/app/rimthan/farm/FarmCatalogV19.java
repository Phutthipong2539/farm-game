package app.rimthan.farm;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Default catalog. Live prices are supplied by the server. */
final class FarmCatalogV19 {
    private FarmCatalogV19() {}
    static final int DEFAULT_BAHT = 10;
    enum Area { FIELD, VEGETABLE, ORCHARD, PADDY, NONE }
    static final class Item {
        final String id, name, category, unit;
        final Area area;
        final int minutes, unitsPerPurchase;
        Item(String id, String name, String category, String unit, Area area, int minutes, int unitsPerPurchase) {
            this.id = id; this.name = name; this.category = category; this.unit = unit;
            this.area = area; this.minutes = minutes; this.unitsPerPurchase = unitsPerPurchase;
        }
    }
    static final List<Item> ITEMS = Collections.unmodifiableList(Arrays.asList(
        new Item("field_1", "ข้าวโพด", "เมล็ดพืชไร่", "ถุง", Area.FIELD, 60, 1),
        new Item("cassava", "มันสำปะหลัง", "ท่อนพันธุ์มันสำปะหลัง", "มัด (10 ต้น)", Area.FIELD, 120, 10),
        new Item("field_3", "อ้อย", "เมล็ดพืชไร่", "ถุง", Area.FIELD, 135, 1),
        new Item("field_4", "ถั่วเหลือง", "เมล็ดพืชไร่", "ถุง", Area.FIELD, 50, 1),
        new Item("field_5", "ถั่วลิสง", "เมล็ดพืชไร่", "ถุง", Area.FIELD, 55, 1),
        new Item("field_6", "ถั่วเขียว", "เมล็ดพืชไร่", "ถุง", Area.FIELD, 25, 1),
        new Item("field_7", "ทานตะวัน", "เมล็ดพืชไร่", "ถุง", Area.FIELD, 65, 1),
        new Item("field_8", "ข้าวฟ่าง", "เมล็ดพืชไร่", "ถุง", Area.FIELD, 55, 1),
        new Item("field_9", "สัปปะรด", "เมล็ดพืชไร่", "ถุง", Area.FIELD, 150, 1),
        new Item("field_10", "มันเทศ", "เมล็ดพืชไร่", "ถุง", Area.FIELD, 70, 1),
        new Item("field_11", "งา", "เมล็ดพืชไร่", "ถุง", Area.FIELD, 50, 1),
        new Item("field_12", "ฝ้าย", "เมล็ดพืชไร่", "ถุง", Area.FIELD, 90, 1),
        new Item("field_13", "ปอ", "เมล็ดพืชไร่", "ถุง", Area.FIELD, 75, 1),
        new Item("field_14", "ละหุ่ง", "เมล็ดพืชไร่", "ถุง", Area.FIELD, 95, 1),
        new Item("field_15", "ถั่วพุ่ม", "เมล็ดพืชไร่", "ถุง", Area.FIELD, 40, 1),
        new Item("field_16", "ข้าวสาลี", "เมล็ดพืชไร่", "ถุง", Area.FIELD, 70, 1),
        new Item("field_17", "ยาสูบ", "เมล็ดพืชไร่", "ถุง", Area.FIELD, 85, 1),
        new Item("vegetable_1", "ผักบุ้ง", "เมล็ดผัก", "ถุง", Area.VEGETABLE, 30, 1),
        new Item("vegetable_2", "ผักโขม", "เมล็ดผัก", "ถุง", Area.VEGETABLE, 32, 1),
        new Item("vegetable_3", "คะน้า", "เมล็ดผัก", "ถุง", Area.VEGETABLE, 40, 1),
        new Item("vegetable_4", "กวางตุ้ง", "เมล็ดผัก", "ถุง", Area.VEGETABLE, 35, 1),
        new Item("vegetable_5", "ผักกาดขาว", "เมล็ดผัก", "ถุง", Area.VEGETABLE, 48, 1),
        new Item("vegetable_6", "ผักกาดเขียว", "เมล็ดผัก", "ถุง", Area.VEGETABLE, 43, 1),
        new Item("vegetable_7", "ผักชี", "เมล็ดผัก", "ถุง", Area.VEGETABLE, 38, 1),
        new Item("vegetable_8", "ขึ้นฉ่าย", "เมล็ดผัก", "ถุง", Area.VEGETABLE, 52, 1),
        new Item("vegetable_9", "กุยช่าย", "เมล็ดผัก", "ถุง", Area.VEGETABLE, 45, 1),
        new Item("vegetable_10", "พริก", "เมล็ดผัก", "ถุง", Area.VEGETABLE, 65, 1),
        new Item("vegetable_11", "มะเขือ", "เมล็ดผัก", "ถุง", Area.VEGETABLE, 70, 1),
        new Item("vegetable_12", "มะเขือเทศ", "เมล็ดผัก", "ถุง", Area.VEGETABLE, 68, 1),
        new Item("vegetable_13", "แตงกวา", "เมล็ดผัก", "ถุง", Area.VEGETABLE, 48, 1),
        new Item("vegetable_14", "มะระ", "เมล็ดผัก", "ถุง", Area.VEGETABLE, 60, 1),
        new Item("vegetable_15", "ฟักแฟง", "เมล็ดผัก", "ถุง", Area.VEGETABLE, 78, 1),
        new Item("vegetable_16", "บวบ", "เมล็ดผัก", "ถุง", Area.VEGETABLE, 57, 1),
        new Item("vegetable_17", "ถั่วฝักยาว", "เมล็ดผัก", "ถุง", Area.VEGETABLE, 50, 1),
        new Item("vegetable_18", "ถั่วลันเตา", "เมล็ดผัก", "ถุง", Area.VEGETABLE, 46, 1),
        new Item("vegetable_19", "หอมแดง", "เมล็ดผัก", "ถุง", Area.VEGETABLE, 62, 1),
        new Item("vegetable_20", "หอมใหญ่", "เมล็ดผัก", "ถุง", Area.VEGETABLE, 80, 1),
        new Item("fruit_1", "มะม่วง", "ไม้ผล", "ต้น", Area.ORCHARD, 180, 1),
        new Item("fruit_2", "มะพร้าว", "ไม้ผล", "ต้น", Area.ORCHARD, 240, 1),
        new Item("fruit_3", "มะขาม", "ไม้ผล", "ต้น", Area.ORCHARD, 220, 1),
        new Item("fruit_4", "ขนุน", "ไม้ผล", "ต้น", Area.ORCHARD, 210, 1),
        new Item("fruit_5", "ละมุด", "ไม้ผล", "ต้น", Area.ORCHARD, 200, 1),
        new Item("fruit_6", "ส้ม", "ไม้ผล", "ต้น", Area.ORCHARD, 155, 1),
        new Item("fruit_7", "ฝรั่ง", "ไม้ผล", "ต้น", Area.ORCHARD, 120, 1),
        new Item("fruit_8", "น้อยหน่า", "ไม้ผล", "ต้น", Area.ORCHARD, 140, 1),
        new Item("fruit_9", "กระท้อน", "ไม้ผล", "ต้น", Area.ORCHARD, 195, 1),
        new Item("fruit_10", "มะละกอ", "ไม้ผล", "ต้น", Area.ORCHARD, 95, 1),
        new Item("fruit_11", "ชมพู่", "ไม้ผล", "ต้น", Area.ORCHARD, 130, 1),
        new Item("fruit_12", "กล้วย", "ไม้ผล", "ต้น", Area.ORCHARD, 85, 1),
        new Item("herb_1", "แคบ้าน", "ผักยืนต้นกับสมุนไพร", "ต้น", Area.ORCHARD, 90, 1),
        new Item("herb_2", "มะรุม", "ผักยืนต้นกับสมุนไพร", "ต้น", Area.ORCHARD, 110, 1),
        new Item("herb_3", "สะเดา", "ผักยืนต้นกับสมุนไพร", "ต้น", Area.ORCHARD, 160, 1),
        new Item("herb_4", "ชะอม", "ผักยืนต้นกับสมุนไพร", "ต้น", Area.ORCHARD, 75, 1),
        new Item("herb_5", "ขี้เหล็ก", "ผักยืนต้นกับสมุนไพร", "ต้น", Area.ORCHARD, 150, 1),
        new Item("herb_6", "ผักหวาน", "ผักยืนต้นกับสมุนไพร", "ต้น", Area.ORCHARD, 125, 1),
        new Item("herb_7", "ขิง", "ผักยืนต้นกับสมุนไพร", "ต้น", Area.ORCHARD, 80, 1),
        new Item("herb_8", "ข่า", "ผักยืนต้นกับสมุนไพร", "ต้น", Area.ORCHARD, 90, 1),
        new Item("herb_9", "ตะไคร้", "ผักยืนต้นกับสมุนไพร", "ต้น", Area.ORCHARD, 65, 1),
        new Item("herb_10", "กะเพรา", "ผักยืนต้นกับสมุนไพร", "ต้น", Area.ORCHARD, 45, 1),
        new Item("herb_11", "โหระพา", "ผักยืนต้นกับสมุนไพร", "ต้น", Area.ORCHARD, 48, 1),
        new Item("flower_1", "มะลิ", "ไม้ดอกไม้ประดับ", "ต้น", Area.ORCHARD, 90, 1),
        new Item("flower_2", "ดาวเรือง", "ไม้ดอกไม้ประดับ", "ต้น", Area.ORCHARD, 55, 1),
        new Item("flower_3", "บานไม่รู้โรย", "ไม้ดอกไม้ประดับ", "ต้น", Area.ORCHARD, 60, 1),
        new Item("flower_4", "กุหลาบ", "ไม้ดอกไม้ประดับ", "ต้น", Area.ORCHARD, 110, 1),
        new Item("flower_5", "ซ่อนกลิ่น", "ไม้ดอกไม้ประดับ", "ต้น", Area.ORCHARD, 85, 1),
        new Item("flower_6", "ปทุมมา", "ไม้ดอกไม้ประดับ", "ต้น", Area.ORCHARD, 95, 1),
        new Item("flower_7", "กระเจียว", "ไม้ดอกไม้ประดับ", "ต้น", Area.ORCHARD, 80, 1),
        new Item("fertilizer", "ปุ๋ย", "ปุ๋ย", "ถุง", Area.NONE, 0, 1)
    ));
}
