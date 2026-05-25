package com.trustactionengine.parser;

import com.trustactionengine.domain.ParseResult;

public interface IntentParser {

    ParseResult parse(String inputText);
}
