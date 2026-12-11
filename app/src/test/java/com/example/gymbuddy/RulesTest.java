package com.example.gymbuddy;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.gymbuddy.data.PasswordHasher;
import com.example.gymbuddy.data.Validator;
import com.example.gymbuddy.model.ClassStatus;
import com.example.gymbuddy.model.ClassType;

import org.junit.Test;

public class RulesTest {

    @Test
    public void classCostsMatchSpec() {
        assertEquals(2900, ClassType.YOGA.enrollmentCost);
        assertEquals(4500, ClassType.BOXING.enrollmentCost);
        assertEquals(2500, ClassType.ZUMBA.enrollmentCost);
        assertEquals("Hatha Yoga", ClassType.YOGA.specialty);
        assertEquals("Boxing Fundamentals", ClassType.BOXING.specialty);
        assertEquals("Zumba Fitness", ClassType.ZUMBA.specialty);
    }

    @Test
    public void classStatusDerivation() {
        assertEquals(ClassStatus.NOT_STARTED, ClassStatus.derive(false, 0, 2));
        assertEquals(ClassStatus.STARTED, ClassStatus.derive(false, 0, 3));
        assertEquals(ClassStatus.STARTED, ClassStatus.derive(false, 3, 3));
        assertEquals(ClassStatus.COMPLETED, ClassStatus.derive(false, 6, 0));
        assertEquals(ClassStatus.CANCELLED, ClassStatus.derive(true, 2, 5));
    }

    @Test
    public void ageMustBe18OrOlder() {
        assertNotNull(Validator.age("17"));
        assertNull(Validator.age("18"));
        assertNotNull(Validator.age("abc"));
        assertNotNull(Validator.age(""));
    }

    @Test
    public void passwordMinimumSixCharacters() {
        assertNotNull(Validator.password("12345"));
        assertNull(Validator.password("123456"));
    }

    @Test
    public void phoneValidation() {
        assertNull(Validator.phone("09171234567"));
        assertNull(Validator.phone("+63 917 123 4567"));
        assertNotNull(Validator.phone("12ab"));
        assertNotNull(Validator.phone(""));
    }

    @Test
    public void passwordHashing() {
        String salt = PasswordHasher.newSalt();
        String hash = PasswordHasher.hash("secret1", salt);
        assertTrue(PasswordHasher.matches("secret1", salt, hash));
        assertFalse(PasswordHasher.matches("secret2", salt, hash));
    }
}
