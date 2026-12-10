private void handleShortAndLongOption(final String hyphenToken) throws ParseException {
        final String token = Util.stripLeadingHyphens(hyphenToken);
        final int pos = indexOfEqual(token);
        if (token.length() == 1) {
            handleSingleShortOption(hyphenToken, token);
        } else if (pos == -1) {
            handleShortAndLongOptionWithoutEqual(hyphenToken, token);
        } else {
            handleShortAndLongOptionWithEqual(hyphenToken, token.substring(0, pos), token.substring(pos + 1));
        }
    }

    private void handleSingleShortOption(final String hyphenToken, final String token) throws ParseException {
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
            handleOptionWithAttachedValue(token, opt);
        } else if (isJavaProperty(token)) {
            handleOptionWithAttachedValue(token, token.substring(0, 1));
        } else {
            handleConcatenatedOptions(hyphenToken);
        }
    }

    private void handleOptionWithAttachedValue(final String token, final String opt) throws ParseException {
        handleOption(options.getOption(opt));
        currentOption.processValue(stripLeadingAndTrailingQuotesDefaultOff(token.substring(opt.length())));
        currentOption = null;
    }

    private void handleShortAndLongOptionWithEqual(final String hyphenToken, final String opt, final String value) throws ParseException {
        if (opt.length() == 1) {
            handleSingleShortOptionWithEqual(hyphenToken, opt, value);
        } else if (isJavaProperty(opt)) {
            handleOption(options.getOption(opt.substring(0, 1)));
            currentOption.processValue(opt.substring(1));
            currentOption.processValue(value);
            currentOption = null;
        } else {
            handleLongOptionWithEqual(hyphenToken);
        }
    }

    private void handleSingleShortOptionWithEqual(final String hyphenToken, final String opt, final String value) throws ParseException {
        final Option option = options.getOption(opt);
        if (option != null && option.acceptsArg()) {
            handleOption(option);
            currentOption.processValue(value);
            currentOption = null;
        } else {
            handleUnknownToken(hyphenToken);
        }
    }