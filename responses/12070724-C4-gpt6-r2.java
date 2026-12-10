private void handleShortAndLongOption(final String hyphenToken) throws ParseException {
        final String token = Util.stripLeadingHyphens(hyphenToken);
        final int pos = indexOfEqual(token);
        if (token.length() == 1) {
            handleSingleCharacterOption(hyphenToken, token);
        } else if (pos == -1) {
            handleShortAndLongOptionWithoutEqual(hyphenToken, token);
        } else {
            handleShortAndLongOptionWithEqual(hyphenToken, token, pos);
        }
    }

    private void handleSingleCharacterOption(final String hyphenToken, final String token) throws ParseException {
        if (options.hasShortOption(token)) {
            handleOption(options.getOption(token));
        } else {
            handleUnknownToken(hyphenToken);
        }
    }

    private void handleShortAndLongOptionWithoutEqual(final String hyphenToken, final String token) throws ParseException {
        if (options.hasShortOption(token)) {
            handleOption(options.getOption(token));
        } else if (!getMatchingLongOptions(token).isEmpty()) {
            handleLongOptionWithoutEqual(hyphenToken);
        } else {
            handlePrefixedOrConcatenatedOption(hyphenToken, token);
        }
    }

    private void handlePrefixedOrConcatenatedOption(final String hyphenToken, final String token) throws ParseException {
        final String opt = getLongPrefix(token);
        if (opt != null && options.getOption(opt).acceptsArg()) {
            handleOption(options.getOption(opt));
            currentOption.processValue(stripLeadingAndTrailingQuotesDefaultOff(token.substring(opt.length())));
            currentOption = null;
        } else if (isJavaProperty(token)) {
            handleOption(options.getOption(token.substring(0, 1)));
            currentOption.processValue(stripLeadingAndTrailingQuotesDefaultOff(token.substring(1)));
            currentOption = null;
        } else {
            handleConcatenatedOptions(hyphenToken);
        }
    }

    private void handleShortAndLongOptionWithEqual(final String hyphenToken, final String token, final int pos)
            throws ParseException {
        final String opt = token.substring(0, pos);
        final String value = token.substring(pos + 1);
        if (opt.length() == 1) {
            handleSingleCharacterOptionWithEqual(hyphenToken, opt, value);
        } else if (isJavaProperty(opt)) {
            handleOption(options.getOption(opt.substring(0, 1)));
            currentOption.processValue(opt.substring(1));
            currentOption.processValue(value);
            currentOption = null;
        } else {
            handleLongOptionWithEqual(hyphenToken);
        }
    }

    private void handleSingleCharacterOptionWithEqual(final String hyphenToken, final String opt, final String value)
            throws ParseException {
        final Option option = options.getOption(opt);
        if (option != null && option.acceptsArg()) {
            handleOption(option);
            currentOption.processValue(value);
            currentOption = null;
        } else {
            handleUnknownToken(hyphenToken);
        }
    }