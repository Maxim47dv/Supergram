package org.telegram.messenger;
import org.junit.Test;
import static org.junit.Assert.*;

public class SupergramTranslationSessionTest {
    @Test public void exactOnlyAndPrivateToEachWindow() {
        SupergramTranslationSession a=new SupergramTranslationSession(), b=new SupergramTranslationSession();
        a.remember("тест","test");
        assertEquals("test",a.find("тест")); assertNull(a.find("Тест")); assertNull(b.find("тест"));
        a.clear(); assertNull(a.find("тест"));
    }
    @Test public void usesLeastRecentlyUsedEntryNotFrequentlyReadMessage() {
        SupergramTranslationSession session=new SupergramTranslationSession();
        for(int i=0;i<48;i++)session.remember("k"+i,"v"+i);
        assertEquals("v0",session.find("k0")); session.remember("k48","v48");
        assertNotNull(session.find("k0")); assertNull(session.find("k1")); assertEquals("v48",session.find("k48"));
    }
    @Test public void boundsCharBudgetAndDoesNotRetainEmptyOrHugeValues() {
        SupergramTranslationSession session=new SupergramTranslationSession();
        String large=new String(new char[40000]).replace('\0','x');
        session.remember("a",large);session.remember("b",large);
        assertNull(session.find("a"));assertEquals(large,session.find("b"));
        session.remember(large,large); assertNull(session.find(large));session.remember("c","");assertNull(session.find("c"));
    }
    @Test public void cancellationsAndDuplicatesNeverReceiveCallbacksTwice() {
        SupergramTranslationSession.Request<String> first=new SupergramTranslationSession.Request<>("done");
        assertTrue(first.active()); assertEquals("done",first.take()); assertFalse(first.active()); assertNull(first.take());
        SupergramTranslationSession.Request<String> second=new SupergramTranslationSession.Request<>("screen");
        second.cancel(); second.cancel(); assertFalse(second.active()); assertNull(second.take());
    }
}
