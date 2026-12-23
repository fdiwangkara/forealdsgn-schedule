package com.foreal.mentoring.fx;

import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.SVGPath;

public final class ForealLogoView {

    private ForealLogoView() {
    }

    public static Group create(double targetSize) {
        SVGPath dot = new SVGPath();
        dot.setContent("M310 337C324.359 337 336 325.359 336 311C336 296.641 324.359 285 310 285C295.641 285 284 296.641 284 311C284 325.359 295.641 337 310 337Z");
        dot.setFill(Color.web("#BDE64E"));

        SVGPath mark = new SVGPath();
        mark.setContent("M32 134.668V308.668H64V133.668H110.594H161.668C186.168 133.668 186.168 162 186.168 169.668C184.284 205.091 150.005 204.834 130.154 204.686C128.934 204.677 127.769 204.668 126.668 204.668V236.668L222.668 336.668H271.668L168.668 234.668C207.068 222.668 217.332 186.5 217.668 169.668C218.552 125.5 181.168 102.668 161.668 102.668H110.594H64C55.6 31.8679 105.167 26.5013 131 32.668V0.667974C42.6 -7.73199 28.1666 65.168 32 102.668H0V134.668H32Z");
        mark.setFill(new LinearGradient(
                -129.667, -182.916,
                277.581, -3.76116,
                false,
                CycleMethod.NO_CYCLE,
                new Stop(0.58818, Color.web("#1246A2")),
                new Stop(0.776368, Color.web("#BDE64E"))
        ));

        Group raw = new Group(dot, mark);
        double scale = targetSize / 337.0;
        raw.setScaleX(scale);
        raw.setScaleY(scale);

        Group wrapper = new Group(raw);
        return wrapper;
    }
}
