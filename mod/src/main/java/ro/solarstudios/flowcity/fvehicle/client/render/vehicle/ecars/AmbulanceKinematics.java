package ro.solarstudios.flowcity.fvehicle.client.render.vehicle.ecars;

import ro.solarstudios.flowcity.fvehicle.client.render.vehicle.ecars.Dacia1310V2Kinematics;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceControl;

public final class AmbulanceKinematics {
    private AmbulanceKinematics() {
    }

    public static Dacia1310V2Kinematics.RiderPose pose(int seat, boolean slim, float wheel, float speed, float turn) {
        if (seat == AmbulanceControl.DRIVER.seatIndex()) {
            return Dacia1310V2Kinematics.evaluateDriverPose(slim, wheel, speed, turn);
        }
        if (seat == AmbulanceControl.ATTENDANT.seatIndex()) {
            return AmbulanceKinematics.evaluateAttendantPose(slim);
        }
        if (seat != AmbulanceControl.STRETCHER.seatIndex()) {
            return Dacia1310V2Kinematics.evaluatePassengerPose(slim, seat, speed, turn);
        }
        float shoulder = slim ? 2.5f : 2.0f;
        return new Dacia1310V2Kinematics.RiderPose(0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, -2.7f, 0.0f, -5.0f, shoulder, 0.0f, -0.04f, 0.0f, 0.04f, -0.13f, 5.0f, shoulder, 0.0f, -0.04f, 0.0f, -0.04f, -0.13f, -1.9f, 12.0f, 0.0f, -0.02f, 0.0f, 0.01f, 0.035f, 1.9f, 12.0f, 0.0f, -0.02f, 0.0f, -0.01f, 0.035f);
    }

    public static Dacia1310V2Kinematics.RiderPose evaluateAttendantPose(boolean slim) {
        float bodyXRot = 0.12f;
        float cosX = (float)Math.cos(bodyXRot);
        float sinX = (float)Math.sin(bodyXRot);
        float waistY = 11.6f;
        float bodyY = waistY - 12.0f * cosX;
        float bodyZ = -12.0f * sinX;
        float shoulder = slim ? 2.5f : 2.0f;
        float armY = bodyY + shoulder * cosX;
        float armZ = bodyZ + shoulder * sinX;
        return new Dacia1310V2Kinematics.RiderPose(0.0f, bodyY, bodyZ, bodyXRot, 0.0f, 0.0f, 0.0f, bodyY, bodyZ, 0.0f, -5.0f, armY, armZ, -0.58f, -0.08f, 0.08f, -0.68f, 5.0f, armY, armZ, -0.58f, 0.08f, -0.08f, -0.68f, -1.9f, waistY, 0.0f, -1.04f, 0.08f, 0.02f, 1.04f, 1.9f, waistY, 0.0f, -1.04f, -0.08f, -0.02f, 1.04f);
    }
}
