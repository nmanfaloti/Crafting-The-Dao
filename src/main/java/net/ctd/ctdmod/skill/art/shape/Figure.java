package net.ctd.ctdmod.skill.art.shape;

import net.minecraft.util.StringRepresentable;

/** Constellations: their stars, as shares of their size, and which are tied to which. */
public enum Figure implements StringRepresentable {
    /** The Northern Dipper. */
    DIPPER("dipper", new double[][] {{-1.0, -0.70}, {-0.62, -0.30}, {-0.22, -0.10}, {0.18, 0.10}, {0.30, 0.66}, {0.92, 0.62}, {0.90, 0.02}}, new int[][] {{0, 1}, {1, 2}, {2, 3}, {3, 4}, {4, 5}, {5, 6}, {6, 3}}),
    /** The Azure Dragon of the East. */
    DRAGON("dragon", new double[][] {{0.95, 0.80}, {0.40, 0.62}, {0.62, 0.10}, {0.05, -0.05}, {-0.45, 0.35}, {-0.72, -0.20}, {-0.35, -0.72}, {0.30, -0.80}}, new int[][] {{0, 1}, {1, 2}, {2, 3}, {3, 4}, {4, 5}, {5, 6}, {6, 7}}),
    /** The White Tiger of the West: its body, and its paws. */
    TIGER("tiger", new double[][] {{-0.50, 0.85}, {0.50, 0.85}, {-0.18, 0.05}, {0.18, 0.05}, {-0.70, -0.80}, {0.70, -0.80}}, new int[][] {{0, 2}, {1, 3}, {2, 3}, {2, 4}, {3, 5}, {0, 1}}),
    /** The Vermilion Bird of the South: two wings and a tail. */
    BIRD("bird", new double[][] {{-1.0, 0.45}, {-0.45, 0.02}, {0, 0.32}, {0.45, 0.02}, {1.0, 0.45}, {0, -0.35}, {-0.30, -0.92}, {0.30, -0.92}}, new int[][] {{0, 1}, {1, 2}, {2, 3}, {3, 4}, {2, 5}, {5, 6}, {5, 7}}),
    /** The Black Tortoise of the North: its shell. */
    TORTOISE("tortoise", new double[][] {{0, 0.90}, {0.78, 0.45}, {0.78, -0.45}, {0, -0.90}, {-0.78, -0.45}, {-0.78, 0.45}}, new int[][] {{0, 1}, {1, 2}, {2, 3}, {3, 4}, {4, 5}, {5, 0}, {5, 2}});

    static final EnumCodec<Figure> CODEC = StringRepresentable.fromEnum(Figure::values);
    private final String key;
    final double[][] stars;
    final int[][] ties;

    Figure(String key, double[][] stars, int[][] ties) {
        this.key = key;
        this.stars = stars;
        this.ties = ties;
    }

    @Override
    public String getSerializedName() {
        return key;
    }
}
