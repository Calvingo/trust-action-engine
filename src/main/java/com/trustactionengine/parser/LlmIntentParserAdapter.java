package com.trustactionengine.parser;

import com.trustactionengine.domain.ParseResult;

public interface LlmIntentParserAdapter {

    ParseResult parse(String scenario, String inputText);
}
