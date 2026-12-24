package qmech.common.qubit;

import com.mojang.serialization.Codec;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import qmech.common.QMLang;
import qmech.physics.quantum.MeasurementBasis;

/** Outcome 0 is the first ket, outcome 1 the second. */
public enum QubitBasis implements StringRepresentable {
    Z("z", MeasurementBasis.Z, "|0⟩", "|1⟩", QMLang.BASIS_Z_HINT),
    X("x", MeasurementBasis.X, "|+⟩", "|−⟩", QMLang.BASIS_X_HINT),
    Y("y", MeasurementBasis.Y, "|+i⟩", "|−i⟩", QMLang.BASIS_Y_HINT);

    public static final Codec<QubitBasis> CODEC = StringRepresentable.fromEnum(QubitBasis::values);

    private final String serializedName;
    private final MeasurementBasis physics;
    private final String zero;
    private final String one;
    private final QMLang hint;

    QubitBasis(String serializedName, MeasurementBasis physics, String zero, String one, QMLang hint) {
        this.serializedName = serializedName;
        this.physics = physics;
        this.zero = zero;
        this.one = one;
        this.hint = hint;
    }

    public MeasurementBasis physics() {
        return physics;
    }

    public String symbol() {
        return name();
    }

    public String ket(int outcome) {
        return outcome == 0 ? zero : one;
    }

    public Component hint() {
        return hint.translate();
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }

    public static QubitBasis byId(int id) {
        QubitBasis[] bases = values();
        return id >= 0 && id < bases.length ? bases[id] : Z;
    }

    public static QubitBasis bySerializedName(String name) {
        for (QubitBasis basis : values()) {
            if (basis.serializedName.equals(name)) {
                return basis;
            }
        }
        return Z;
    }
}
