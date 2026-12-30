package studio.drive.garage;

enum CarModel {
    TAYCAN("taycan", 0, true, "Taycan", "我的 Taycan", "Taycan", 84, 390, 29866, R.drawable.taycan),
    CARRERA("carrera", 0, false, "911 Carrera S", "我的 911", "911 Carrera S", 62, 324, 7545, R.drawable.carrera),
    BMW_M4("bmw_m4", 1, false, "BMW M4 雷霆版", "BMW M4", "BMW M4", 76, 485, 12680, R.drawable.bmw_m4),
    BMW_M3("bmw_m3", 1, false, "BMW M3 雷霆版", "BMW M3", "BMW M3", 68, 440, 18420, R.drawable.bmw_m3),
    BMW_X7("bmw_x7", 1, false, "BMW X7 M60i", "BMW X7", "BMW X7 M60i", 82, 610, 9350, R.drawable.bmw_x7),
    BENZ_G("benz_g", 2, false, "梅赛德斯-奔驰 G 500", "G 500", "G 500", 78, 560, 15200, R.drawable.mb_g),
    BENZ_MAYBACH("benz_maybach", 2, false, "梅赛德斯-迈巴赫 S 680", "Maybach S 680", "Maybach S 680", 85, 690, 8960, R.drawable.mb_maybach),
    BENZ_E("benz_e", 2, false, "梅赛德斯-奔驰 E 300 L", "E 300 L", "E 300 L", 72, 640, 21350, R.drawable.mb_e);

    static final int BRAND_PORSCHE = 0;
    static final int BRAND_BMW = 1;
    static final int BRAND_BENZ = 2;

    final String key;
    final int brand;
    final boolean electric;
    final String label;
    final String defaultCn;
    final String defaultEn;
    final int defaultEnergy;
    final int defaultRangeKm;
    final int defaultMileageKm;
    final int photoRes;

    CarModel(String key, int brand, boolean electric, String label, String defaultCn, String defaultEn,
             int defaultEnergy, int defaultRangeKm, int defaultMileageKm, int photoRes) {
        this.key = key;
        this.brand = brand;
        this.electric = electric;
        this.label = label;
        this.defaultCn = defaultCn;
        this.defaultEn = defaultEn;
        this.defaultEnergy = defaultEnergy;
        this.defaultRangeKm = defaultRangeKm;
        this.defaultMileageKm = defaultMileageKm;
        this.photoRes = photoRes;
    }

    static CarModel fromKey(String key) {
        if (key != null) {
            for (CarModel m : values()) {
                if (m.key.equals(key)) return m;
            }
        }
        return TAYCAN;
    }
}
