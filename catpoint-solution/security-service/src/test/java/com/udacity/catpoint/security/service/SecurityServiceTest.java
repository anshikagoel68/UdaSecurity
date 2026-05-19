package com.udacity.catpoint.security.service;

import com.udacity.catpoint.image.ImageService;
import com.udacity.catpoint.security.application.StatusListener;
import com.udacity.catpoint.security.data.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for SecurityService covering all 11 application requirements.
 * SecurityRepository and ImageService are mocked to isolate SecurityService behavior.
 */
@ExtendWith(MockitoExtension.class)
class SecurityServiceTest {

    @Mock private SecurityRepository securityRepository;
    @Mock private ImageService imageService;

    private SecurityService securityService;

    private Sensor createSensor(boolean active) {
        Sensor sensor = new Sensor("sensor-" + UUID.randomUUID(), SensorType.DOOR);
        sensor.setActive(active);
        return sensor;
    }

    @BeforeEach
    void init() {
        securityService = new SecurityService(securityRepository, imageService);
    }

    // Req 1: If alarm is armed and a sensor becomes activated, put the system into pending alarm status.
    @ParameterizedTest
    @EnumSource(value = ArmingStatus.class, names = {"ARMED_HOME", "ARMED_AWAY"})
    @DisplayName("Req 1: Alarm armed, sensor activated → PENDING_ALARM")
    void sensorActivated_alarmArmedAndStatusNoAlarm_alarmStatusPending(ArmingStatus armingStatus) {
        Sensor sensor = createSensor(false);
        when(securityRepository.getArmingStatus()).thenReturn(armingStatus);
        when(securityRepository.getAlarmStatus()).thenReturn(AlarmStatus.NO_ALARM);
        securityService.changeSensorActivationStatus(sensor, true);
        verify(securityRepository).setAlarmStatus(AlarmStatus.PENDING_ALARM);
    }

    // Req 2: If alarm is armed and a sensor becomes activated and system is already pending, set off the alarm.
    @ParameterizedTest
    @EnumSource(value = ArmingStatus.class, names = {"ARMED_HOME", "ARMED_AWAY"})
    @DisplayName("Req 2: Alarm armed, sensor activated, status PENDING → ALARM")
    void sensorActivated_alarmArmedAndStatusPending_alarmStatusAlarm(ArmingStatus armingStatus) {
        Sensor sensor = createSensor(false);
        when(securityRepository.getArmingStatus()).thenReturn(armingStatus);
        when(securityRepository.getAlarmStatus()).thenReturn(AlarmStatus.PENDING_ALARM);
        securityService.changeSensorActivationStatus(sensor, true);
        verify(securityRepository).setAlarmStatus(AlarmStatus.ALARM);
    }

    // Req 3: If pending alarm and all sensors are inactive, return to no alarm state.
    @Test
    @DisplayName("Req 3: Status PENDING, all sensors inactive → NO_ALARM")
    void allSensorsInactive_alarmStatusPending_alarmStatusNoAlarm() {
        Sensor sensor = createSensor(true);
        Set<Sensor> sensors = new HashSet<>();
        sensors.add(createSensor(false));
        when(securityRepository.getAlarmStatus()).thenReturn(AlarmStatus.PENDING_ALARM);
        when(securityRepository.getSensors()).thenReturn(sensors);
        securityService.changeSensorActivationStatus(sensor, false);
        verify(securityRepository).setAlarmStatus(AlarmStatus.NO_ALARM);
    }

    // Req 4: If alarm is active, change in sensor state should not affect the alarm state.
    @Test
    @DisplayName("Req 4: Alarm active, sensor activated → alarm state unchanged")
    void sensorActivated_alarmStatusAlarm_alarmStateNotChanged() {
        Sensor sensor = createSensor(false);
        when(securityRepository.getArmingStatus()).thenReturn(ArmingStatus.ARMED_AWAY);
        when(securityRepository.getAlarmStatus()).thenReturn(AlarmStatus.ALARM);
        securityService.changeSensorActivationStatus(sensor, true);
        verify(securityRepository, never()).setAlarmStatus(any());
    }

    @Test
    @DisplayName("Req 4: Alarm active, sensor deactivated → alarm state unchanged")
    void sensorDeactivated_alarmStatusAlarm_alarmStateNotChanged() {
        Sensor sensor = createSensor(true);
        when(securityRepository.getAlarmStatus()).thenReturn(AlarmStatus.ALARM);
        securityService.changeSensorActivationStatus(sensor, false);
        verify(securityRepository, never()).setAlarmStatus(any());
    }

    // Req 5: If a sensor is activated while already active and system is in pending state, change to alarm.
    @Test
    @DisplayName("Req 5: Sensor already active, re-activated, status PENDING → ALARM")
    void sensorActivated_sensorAlreadyActiveAndStatusPending_alarmStatusAlarm() {
        Sensor sensor = createSensor(true);
        when(securityRepository.getAlarmStatus()).thenReturn(AlarmStatus.PENDING_ALARM);
        securityService.changeSensorActivationStatus(sensor, true);
        verify(securityRepository).setAlarmStatus(AlarmStatus.ALARM);
    }

    // Req 6: If a sensor is deactivated while already inactive, make no changes to the alarm state.
    @Test
    @DisplayName("Req 6: Sensor already inactive, deactivated → alarm state unchanged")
    void sensorDeactivated_sensorAlreadyInactive_alarmStateNotChanged() {
        Sensor sensor = createSensor(false);
        securityService.changeSensorActivationStatus(sensor, false);
        verify(securityRepository, never()).setAlarmStatus(any());
    }

    // Req 7: If camera image contains a cat while system is armed-home, put system into alarm status.
    @Test
    @DisplayName("Req 7: Cat detected, system ARMED_HOME → ALARM")
    void imageAnalyzed_catDetectedAndStatusArmedHome_alarmStatusAlarm() {
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        when(securityRepository.getArmingStatus()).thenReturn(ArmingStatus.ARMED_HOME);
        when(imageService.imageContainsCat(any(), anyFloat())).thenReturn(true);
        securityService.processImage(image);
        verify(securityRepository).setAlarmStatus(AlarmStatus.ALARM);
    }

    // Req 8: If camera image does not contain a cat, change status to no alarm as long as sensors are not active.
    @Test
    @DisplayName("Req 8: No cat detected, no active sensors → NO_ALARM")
    void imageAnalyzed_noCatDetectedAndNoActiveSensors_alarmStatusNoAlarm() {
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        when(imageService.imageContainsCat(any(), anyFloat())).thenReturn(false);
        when(securityRepository.getSensors()).thenReturn(Set.of(createSensor(false)));
        securityService.processImage(image);
        verify(securityRepository).setAlarmStatus(AlarmStatus.NO_ALARM);
    }

    @Test
    @DisplayName("Req 8: No cat detected, active sensor present → alarm NOT cleared")
    void imageAnalyzed_noCatDetectedButSensorActive_alarmNotCleared() {
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        when(imageService.imageContainsCat(any(), anyFloat())).thenReturn(false);
        when(securityRepository.getSensors()).thenReturn(Set.of(createSensor(true)));
        securityService.processImage(image);
        verify(securityRepository, never()).setAlarmStatus(AlarmStatus.NO_ALARM);
    }

    // Req 9: If the system is disarmed, set the status to no alarm.
    @Test
    @DisplayName("Req 9: System disarmed → NO_ALARM")
    void systemDisarmed_alarmStatusSetToNoAlarm() {
        securityService.setArmingStatus(ArmingStatus.DISARMED);
        verify(securityRepository).setAlarmStatus(AlarmStatus.NO_ALARM);
    }

    // Req 10: If the system is armed, reset all sensors to inactive.
    @ParameterizedTest
    @EnumSource(value = ArmingStatus.class, names = {"ARMED_HOME", "ARMED_AWAY"})
    @DisplayName("Req 10: System armed → all sensors reset to inactive")
    void systemArmed_allSensorsResetToInactive(ArmingStatus armingStatus) {
        Sensor sensor1 = createSensor(true);
        Sensor sensor2 = createSensor(true);
        Set<Sensor> sensors = new HashSet<>();
        sensors.add(sensor1);
        sensors.add(sensor2);
        when(securityRepository.getSensors()).thenReturn(sensors);
        securityService.setArmingStatus(armingStatus);
        assertFalse(sensor1.getActive(), "Sensor 1 should be inactive after arming");
        assertFalse(sensor2.getActive(), "Sensor 2 should be inactive after arming");
        verify(securityRepository, times(2)).updateSensor(any(Sensor.class));
    }

    // Req 11: If the system is armed-home while the camera shows a cat, set the alarm status to alarm.
    @Test
    @DisplayName("Req 11: System ARMED_HOME, cat detected → ALARM")
    void systemArmedHome_catDetected_alarmStatusAlarm() {
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        when(securityRepository.getArmingStatus()).thenReturn(ArmingStatus.ARMED_HOME);
        when(imageService.imageContainsCat(any(), anyFloat())).thenReturn(true);
        securityService.processImage(image);
        verify(securityRepository).setAlarmStatus(AlarmStatus.ALARM);
    }

    // ── Additional coverage tests ────────────────────────────────────────────────

    @Test
    @DisplayName("Cat detected, system ARMED_AWAY → alarm not triggered")
    void imageAnalyzed_catDetectedAndStatusArmedAway_alarmNotTriggered() {
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        when(securityRepository.getArmingStatus()).thenReturn(ArmingStatus.ARMED_AWAY);
        when(imageService.imageContainsCat(any(), anyFloat())).thenReturn(true);
        securityService.processImage(image);
        verify(securityRepository, never()).setAlarmStatus(AlarmStatus.ALARM);
    }

    @Test
    @DisplayName("Cat detected, system DISARMED → alarm not triggered")
    void imageAnalyzed_catDetectedAndSystemDisarmed_alarmNotTriggered() {
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        when(securityRepository.getArmingStatus()).thenReturn(ArmingStatus.DISARMED);
        when(imageService.imageContainsCat(any(), anyFloat())).thenReturn(true);
        securityService.processImage(image);
        verify(securityRepository, never()).setAlarmStatus(AlarmStatus.ALARM);
    }

    @Test
    @DisplayName("Sensor activated while DISARMED → no alarm change")
    void sensorActivated_systemDisarmed_noAlarmChange() {
        Sensor sensor = createSensor(false);
        when(securityRepository.getArmingStatus()).thenReturn(ArmingStatus.DISARMED);
        securityService.changeSensorActivationStatus(sensor, true);
        verify(securityRepository, never()).setAlarmStatus(any());
    }

    @Test
    @DisplayName("Sensor deactivated, another still active, status PENDING → stays PENDING")
    void sensorDeactivated_anotherSensorStillActiveAndStatusPending_alarmStaysPending() {
        Sensor sensor = createSensor(true);
        Set<Sensor> sensors = new HashSet<>();
        sensors.add(createSensor(true));
        when(securityRepository.getAlarmStatus()).thenReturn(AlarmStatus.PENDING_ALARM);
        when(securityRepository.getSensors()).thenReturn(sensors);
        securityService.changeSensorActivationStatus(sensor, false);
        verify(securityRepository, never()).setAlarmStatus(AlarmStatus.NO_ALARM);
    }

    @Test
    @DisplayName("StatusListener added and removed without error")
    void statusListener_addedAndRemoved_noException() {
        StatusListener listener = mock(StatusListener.class);
        securityService.addStatusListener(listener);
        securityService.removeStatusListener(listener);
    }

    @Test
    @DisplayName("addSensor delegates to repository")
    void addSensor_called_repositoryUpdated() {
        Sensor sensor = createSensor(false);
        securityService.addSensor(sensor);
        verify(securityRepository).addSensor(sensor);
    }

    @Test
    @DisplayName("removeSensor delegates to repository")
    void removeSensor_called_repositoryUpdated() {
        Sensor sensor = createSensor(false);
        securityService.removeSensor(sensor);
        verify(securityRepository).removeSensor(sensor);
    }

    @Test
    @DisplayName("getAlarmStatus returns value from repository")
    void getAlarmStatus_returnsRepositoryValue() {
        when(securityRepository.getAlarmStatus()).thenReturn(AlarmStatus.NO_ALARM);
        assertEquals(AlarmStatus.NO_ALARM, securityService.getAlarmStatus());
    }

    @Test
    @DisplayName("getArmingStatus returns value from repository")
    void getArmingStatus_returnsRepositoryValue() {
        when(securityRepository.getArmingStatus()).thenReturn(ArmingStatus.DISARMED);
        assertEquals(ArmingStatus.DISARMED, securityService.getArmingStatus());
    }
}
