private void handleShortAndLongOption(final String hyphenToken) throws ParseException {
        final String token = Util.stripLeadingHyphens(hyphenToken);
        final int pos = indexOfEqual(token);
        if (token.length() == 1) {
            handleSingleCharacterOption(token, hyphenToken);
        } else if (pos == -1) {
            handleOptionWithoutEqual(token, hyphenToken);
        } else {
            handleOptionWithEqual(token, pos, hyphenToken);
        }
    }

    private void handleSingleCharacterOption(final String token, final String hyphenToken) throws ParseException {
        if (options.hasShortOption(token)) {
            handleOption(options.getOption(token));
        } else {
            handleUnknownToken(hyphenToken);
        }
    }

    private void handleOptionWithoutEqual(final String token, final String hyphenToken) throws ParseException {
        if (options.hasShortOption(token)) {
            handleOption(options.getOption(token));
        } else if (!getMatchingLongOptions(token).isEmpty()) {
            handleLongOptionWithoutEqual(hyphenToken);
        } else {
            handleLongPrefixOrConcatenatedOptions(token, hyphenToken);
        }
    }

    private void handleLongPrefixOrConcatenatedOptions(final String token, final String hyphenToken) throws ParseException {
        final String opt = getLongPrefix(token);
        if (opt != null && options.getOption(opt).acceptsArg()) {
            handleOptionWithSingleValue(options.getOption(opt), stripLeadingAndTrailingQuotesDefaultOff(token.substring(opt.length())));
        } else if (isJavaProperty(token)) {
            handleOptionWithSingleValue(options.getOption(token.substring(0, 1)), stripLeadingAndTrailingQuotesDefaultOff(token.substring(1)));
        } else {
            handleConcatenatedOptions(hyphenToken);
        }
    }

    private void handleOptionWithEqual(final String token, final int pos, final String hyphenToken) throws ParseException {
        final String opt = token.substring(0, pos);
        final String value = token.substring(pos + 1);
        if (opt.length() == 1) {
            handleShortOptionWithEqual(opt, value, hyphenToken);
        } else if (isJavaProperty(opt)) {
            handleOption(options.getOption(opt.substring(0, 1)));
            currentOption.processValue(opt.substring(1));
            currentOption.processValue(value);
            currentOption = null;
        } else {
            handleLongOptionWithEqual(hyphenToken);
        }
    }

    private void handleShortOptionWithEqual(final String opt, final String value, final String hyphenToken) throws ParseException {
        final Option option = options.getOption(opt);
        if (option != null && option.acceptsArg()) {
            handleOptionWithSingleValue(option, value);
        } else {
            handleUnknownToken(hyphenToken);
        }
    }

    private void handleOptionWithSingleValue(final Option option, final String value) throws ParseException {
        handleOption(option);
        currentOption.processValue(value);
        currentOption = null;
    }