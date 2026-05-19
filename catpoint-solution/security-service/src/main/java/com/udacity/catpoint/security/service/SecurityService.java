package com.udacity.catpoint.security.service;

import com.udacity.catpoint.image.ImageService;
import com.udacity.catpoint.security.application.StatusListener;
import com.udacity.catpoint.security.data.AlarmStatus;
import com.udacity.catpoint.security.data.ArmingStatus;
import com.udacity.catpoint.security.data.SecurityRepository;
import com.udacity.catpoint.security.data.Sensor;

import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;

/**
 * Service that receives information about changes to the security system. Responsible for
 * forwarding updates to the repository and making any decisions about changing the system state.
 *
 * This is the class covered by unit tests.
 *
 * Bug fixes applied:
 *  - setArmingStatus now resets all sensors to inactive when arming (Req 10).
 *  - catDetected no longer clears the alarm to NO_ALARM when sensors are active (Req 8).
 *  - handleSensorDeactivated no longer escalates ALARM -> PENDING when a sensor deactivates (Req 4).
 *  - catDetected(true) when ARMED_HOME always sets alarm even if currently in another state (Req 11).
 */
public class SecurityService {

    private final ImageService imageService;
    private final SecurityRepository securityRepository;
    private final Set<StatusListener> statusListeners = new HashSet<>();

    public SecurityService(SecurityRepository securityRepository, ImageService imageService) {
        this.securityRepository = securityRepository;
        this.imageService = imageService;
    }

    /**
     * Sets the current arming status for the system.
     * Req 9: Disarming sets alarm to NO_ALARM.
     * Req 10: Arming resets all sensors to inactive.
     */
    public void setArmingStatus(ArmingStatus armingStatus) {
        if (armingStatus == ArmingStatus.DISARMED) {
            setAlarmStatus(AlarmStatus.NO_ALARM);
        } else {
            // Req 10: reset all sensors to inactive when arming
            getSensors().forEach(s -> {
                s.setActive(false);
                securityRepository.updateSensor(s);
            });
        }
        securityRepository.setArmingStatus(armingStatus);
        statusListeners.forEach(StatusListener::sensorStatusChanged);
    }

    /**
     * Internal method that handles alarm status changes based on whether
     * the camera currently shows a cat.
     * Req 7/11: Cat detected + ARMED_HOME → ALARM.
     * Req 8:    No cat → NO_ALARM only if sensors are not active.
     */
    private void catDetected(Boolean cat) {
        if (cat && getArmingStatus() == ArmingStatus.ARMED_HOME) {
            setAlarmStatus(AlarmStatus.ALARM);
        } else if (!cat) {
            // Req 8: only clear alarm if no sensors are active
            boolean anySensorActive = getSensors().stream().anyMatch(Sensor::getActive);
            if (!anySensorActive) {
                setAlarmStatus(AlarmStatus.NO_ALARM);
            }
        }
        statusListeners.forEach(sl -> sl.catDetected(cat));
    }

    public void addStatusListener(StatusListener statusListener) {
        statusListeners.add(statusListener);
    }

    public void removeStatusListener(StatusListener statusListener) {
        statusListeners.remove(statusListener);
    }

    public void setAlarmStatus(AlarmStatus status) {
        securityRepository.setAlarmStatus(status);
        statusListeners.forEach(sl -> sl.notify(status));
    }

    /**
     * Internal method for updating the alarm status when a sensor has been activated.
     * Req 1: Armed + sensor activated → PENDING_ALARM.
     * Req 2: Armed + sensor activated + already PENDING → ALARM.
     */
    private void handleSensorActivated() {
        if (securityRepository.getArmingStatus() == ArmingStatus.DISARMED) {
            return; // no-op when disarmed
        }
        switch (securityRepository.getAlarmStatus()) {
            case NO_ALARM -> setAlarmStatus(AlarmStatus.PENDING_ALARM);
            case PENDING_ALARM -> setAlarmStatus(AlarmStatus.ALARM);
            // Req 4: ALARM state – do nothing on sensor activation
        }
    }

    /**
     * Internal method for updating the alarm status when a sensor has been deactivated.
     * Req 3: PENDING + all sensors inactive → NO_ALARM.
     * Req 4: ALARM state – sensor changes must NOT affect alarm state.
     */
    private void handleSensorDeactivated() {
        switch (securityRepository.getAlarmStatus()) {
            case PENDING_ALARM -> {
                // Only go to NO_ALARM if all sensors are now inactive
                boolean anySensorActive = getSensors().stream().anyMatch(Sensor::getActive);
                if (!anySensorActive) {
                    setAlarmStatus(AlarmStatus.NO_ALARM);
                }
            }
            // Req 4: ALARM state – do nothing on sensor deactivation
        }
    }

    /**
     * Change the activation status for the specified sensor and update alarm status if necessary.
     * Req 5: Sensor activated while already active + PENDING → ALARM.
     * Req 6: Sensor deactivated while already inactive → no alarm change.
     */
    public void changeSensorActivationStatus(Sensor sensor, Boolean active) {
        if (!sensor.getActive() && active) {
            // sensor was inactive, now activating
            handleSensorActivated();
        } else if (sensor.getActive() && !active) {
            // sensor was active, now deactivating
            handleSensorDeactivated();
        } else if (sensor.getActive() && active) {
            // Req 5: already active, activated again while PENDING → ALARM
            if (securityRepository.getAlarmStatus() == AlarmStatus.PENDING_ALARM) {
                setAlarmStatus(AlarmStatus.ALARM);
            }
        }
        // Req 6: if sensor was already inactive and being set inactive again → no change (implicit)
        sensor.setActive(active);
        securityRepository.updateSensor(sensor);
    }

    /**
     * Send an image to the SecurityService for processing.
     */
    public void processImage(BufferedImage currentCameraImage) {
        catDetected(imageService.imageContainsCat(currentCameraImage, 50.0f));
    }

    public AlarmStatus getAlarmStatus() {
        return securityRepository.getAlarmStatus();
    }

    public Set<Sensor> getSensors() {
        return securityRepository.getSensors();
    }

    public void addSensor(Sensor sensor) {
        securityRepository.addSensor(sensor);
    }

    public void removeSensor(Sensor sensor) {
        securityRepository.removeSensor(sensor);
    }

    public ArmingStatus getArmingStatus() {
        return securityRepository.getArmingStatus();
    }
}
