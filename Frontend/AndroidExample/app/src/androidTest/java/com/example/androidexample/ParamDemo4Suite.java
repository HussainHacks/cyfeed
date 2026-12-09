package com.example.androidexample;
import org.junit.runner.RunWith;
import org.junit.runners.Suite;
/** Param workflows plus shared rule regressions; no teammate UI suites are attributed to Param. */
@RunWith(Suite.class)
@Suite.SuiteClasses({ParamSystemTest.class, ParamDemo4SystemTest.class, EventEmailStatusTest.class, EventNotificationTest.class, OrganizationPermissionsTest.class, EventPermissionsTest.class, EventScheduleTest.class, EventSearchTest.class, OrganizationSearchTest.class, EventAttendanceTest.class, PersonalScheduleTest.class, NotificationEndpointTest.class, SavedEventsStoreTest.class, EventNotificationParsingTest.class})
public class ParamDemo4Suite {}
