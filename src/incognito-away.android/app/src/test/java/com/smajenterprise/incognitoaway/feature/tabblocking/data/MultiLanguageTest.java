package com.smajenterprise.incognitoaway.feature.tabblocking.data;


import java.util.Date;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * @see <a href="http://d.android.com/tools/testing">Testing documentation</a>
 */
public class MultiLanguageTest {

    @Test
    public void languageTest_1() throws Exception
    {
        boolean expectedVal = true;

        String nonEnglishValue = "blah blah inkognito blah blah";

        Translator translator = new IncognitoWordTranslator();
        boolean isMatched = translator.checkSentenceContainsWord(nonEnglishValue);

        assertEquals(expectedVal, isMatched);
    }

    @Test
    public void languageTest_2() throws Exception
    {
        boolean expectedVal = true;

        String nonEnglishValue = "blah blah инцогнито blah blah";

        Translator translator = new IncognitoWordTranslator();
        boolean isMatched = translator.checkSentenceContainsWord(nonEnglishValue);

        assertEquals(expectedVal, isMatched);
    }


    @Test
    public void languageTest_3() throws Exception
    {
        boolean expectedVal = false;

        String nonEnglishValue = "blah blah !!@# blah blah";

        Translator translator = new IncognitoWordTranslator();
        boolean isMatched = translator.checkSentenceContainsWord(nonEnglishValue);

        assertEquals(expectedVal, isMatched);
    }





}