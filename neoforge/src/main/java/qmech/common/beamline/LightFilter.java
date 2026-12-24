package qmech.common.beamline;

import com.mojang.serialization.Codec;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import qmech.common.QMLang;
import qmech.physics.optics.DeBroglie;

/**
 * The filters of a Light Source, a mercury-vapour lamp. Each filter passes one of the lamp's lines; without one, all
 * five shine at once, each photon from any of them equally often.
 * <p>
 * The lines are mercury's strongest in and near the visible (NIST Atomic Spectra Database), to the nearest nanometre:
 * the yellow doublet at 577.0 and 579.1 nm counts as one line at 578 nm.
 */
public enum LightFilter implements StringRepresentable {
    NONE("none", 0, QMLang.FILTER_NONE),
    YELLOW("yellow", 578, QMLang.FILTER_YELLOW),
    GREEN("green", 546, QMLang.FILTER_GREEN),
    BLUE("blue", 436, QMLang.FILTER_BLUE),
    VIOLET("violet", 405, QMLang.FILTER_VIOLET),
    ULTRAVIOLET("ultraviolet", 365, QMLang.FILTER_ULTRAVIOLET);

    public static final Codec<LightFilter> CODEC = StringRepresentable.fromEnum(LightFilter::values);

    private final String serializedName;
    private final int wavelengthNm;
    private final QMLang name;
    /** Shared with the Photoelectric Cell's hot path, which only reads it; {@link #photonEnergiesEv()} hands out copies. */
    private double[] photonEnergiesEv;

    LightFilter(String serializedName, int wavelengthNm, QMLang name) {
        this.serializedName = serializedName;
        this.wavelengthNm = wavelengthNm;
        this.name = name;
    }

    static {
        double[] all = new double[values().length - 1];
        for (LightFilter filter : values()) {
            if (filter != NONE) {
                // Divided rather than multiplied by 1e-9, so it rounds correctly.
                filter.photonEnergiesEv = new double[] {DeBroglie.photonEnergyEv(filter.wavelengthNm / 1e9)};
                all[filter.ordinal() - 1] = filter.photonEnergiesEv[0];
            }
        }
        NONE.photonEnergiesEv = all;
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }

    /** 0 for no filter. */
    public int wavelengthNm() {
        return wavelengthNm;
    }

    /** In eV: one line, or every line without a filter. */
    public double[] photonEnergiesEv() {
        return photonEnergiesEv.clone();
    }

    double[] sharedPhotonEnergiesEv() {
        return photonEnergiesEv;
    }

    public Component displayName() {
        return name.translate();
    }

    public Component describe() {
        return this == NONE ? QMLang.FILTER_ALL_LINES.translate() : QMLang.FILTER_LINE.translate(name.translate(), wavelengthNm);
    }

    public static LightFilter byId(int id) {
        LightFilter[] values = values();
        return id >= 0 && id < values.length ? values[id] : NONE;
    }

    public static LightFilter bySerializedName(String name) {
        for (LightFilter filter : values()) {
            if (filter.serializedName.equals(name)) {
                return filter;
            }
        }
        return NONE;
    }
}
