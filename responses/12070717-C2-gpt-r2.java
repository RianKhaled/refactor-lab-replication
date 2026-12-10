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
        if (OptionFormatter.DEFAULT_OPT_PREFIX.equals(token) || OptionFormatter.DEFAULT_LONG_OPT_PREFIX.equals(token)) {
            tokens.add(token);
        } else if (token.startsWith(OptionFormatter.DEFAULT_LONG_OPT_PREFIX)) {
            processLongOptionToken(options, token, stopAtNonOption);
        } else if (token.startsWith(OptionFormatter.DEFAULT_OPT_PREFIX)) {
            processSingleHyphenToken(options, token, stopAtNonOption);
        } else {
            processNonOptionToken(token, stopAtNonOption);
        }
    }

    private void processLongOptionToken(final Options options, final String token, final boolean stopAtNonOption) throws ParseException {
        final int pos = DefaultParser.indexOfEqual(token);
        final String opt = pos == -1 ? token : token.substring(0, pos);
        final List<String> matchingOpts = options.getMatchingOptions(opt);
        if (matchingOpts.isEmpty()) {
            processNonOptionToken(token, stopAtNonOption);
            return;
        }
        currentOption = resolveMatchingOption(options, opt, matchingOpts);
        tokens.add(OptionFormatter.DEFAULT_LONG_OPT_PREFIX + currentOption.getLongOpt());
        if (pos != -1) {
            tokens.add(token.substring(pos + 1));
        }
    }

    private void processSingleHyphenToken(final Options options, final String token, final boolean stopAtNonOption) throws ParseException {
        if (token.length() == 2 || options.hasOption(token)) {
            processOptionToken(token, stopAtNonOption);
        } else if (!options.getMatchingOptions(token).isEmpty()) {
            final Option opt = resolveMatchingOption(options, token, options.getMatchingOptions(token));
            processOptionToken(OptionFormatter.DEFAULT_OPT_PREFIX + opt.getLongOpt(), stopAtNonOption);
        } else {
            burstToken(token, stopAtNonOption);
        }
    }

    private Option resolveMatchingOption(final Options options, final String opt, final List<String> matchingOpts) throws AmbiguousOptionException {
        if (matchingOpts.size() > 1) {
            throw new AmbiguousOptionException(opt, matchingOpts);
        }
        return options.getOption(matchingOpts.get(0));
    }