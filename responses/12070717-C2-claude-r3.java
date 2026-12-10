protected String[] flatten(final Options options, final String[] arguments, final boolean stopAtNonOption) throws ParseException {
        init();
        this.options = options;
        final Iterator<String> iter = Arrays.asList(arguments).iterator();
        while (iter.hasNext()) {
            final String token = iter.next();
            if (token != null) {
                processToken(options, token, stopAtNonOption);
            }
            addRemaining(iter);
        }
        return tokens.toArray(Util.EMPTY_STRING_ARRAY);
    }

    private void processToken(final Options options, final String token, final boolean stopAtNonOption) throws ParseException {
        if (isHyphenOnly(token)) {
            tokens.add(token);
        } else if (token.startsWith(OptionFormatter.DEFAULT_LONG_OPT_PREFIX)) {
            processLongOptionToken(options, token, stopAtNonOption);
        } else if (token.startsWith(OptionFormatter.DEFAULT_OPT_PREFIX)) {
            processShortOrBurstToken(options, token, stopAtNonOption);
        } else {
            processNonOptionToken(token, stopAtNonOption);
        }
    }

    private boolean isHyphenOnly(final String token) {
        return OptionFormatter.DEFAULT_OPT_PREFIX.equals(token) || OptionFormatter.DEFAULT_LONG_OPT_PREFIX.equals(token);
    }

    private void processLongOptionToken(final Options options, final String token, final boolean stopAtNonOption) throws ParseException {
        final int pos = DefaultParser.indexOfEqual(token);
        final String opt = pos == -1 ? token : token.substring(0, pos);
        final List<String> matchingOpts = options.getMatchingOptions(opt);
        if (matchingOpts.isEmpty()) {
            processNonOptionToken(token, stopAtNonOption);
        } else if (matchingOpts.size() > 1) {
            throw new AmbiguousOptionException(opt, matchingOpts);
        } else {
            addResolvedLongOption(options, matchingOpts.get(0), token, pos);
        }
    }

    private void addResolvedLongOption(final Options options, final String matchingOpt, final String token, final int pos) {
        currentOption = options.getOption(matchingOpt);
        tokens.add(OptionFormatter.DEFAULT_LONG_OPT_PREFIX + currentOption.getLongOpt());
        if (pos != -1) {
            tokens.add(token.substring(pos + 1));
        }
    }

    private void processShortOrBurstToken(final Options options, final String token, final boolean stopAtNonOption) throws ParseException {
        if (token.length() == 2 || options.hasOption(token)) {
            processOptionToken(token, stopAtNonOption);
        } else if (!options.getMatchingOptions(token).isEmpty()) {
            processPartialShortOption(options, token, stopAtNonOption);
        } else {
            burstToken(token, stopAtNonOption);
        }
    }

    private void processPartialShortOption(final Options options, final String token, final boolean stopAtNonOption) throws ParseException {
        final List<String> matchingOpts = options.getMatchingOptions(token);
        if (matchingOpts.size() > 1) {
            throw new AmbiguousOptionException(token, matchingOpts);
        }
        final Option opt = options.getOption(matchingOpts.get(0));
        processOptionToken(OptionFormatter.DEFAULT_OPT_PREFIX + opt.getLongOpt(), stopAtNonOption);
    }