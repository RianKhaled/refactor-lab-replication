protected String[] flatten(final Options options, final String[] arguments, final boolean stopAtNonOption) throws ParseException {
        init();
        this.options = options;
        final Iterator<String> iter = Arrays.asList(arguments).iterator();
        while (iter.hasNext()) {
            final String token = iter.next();
            if (token != null) {
                processFlattenToken(options, token, stopAtNonOption);
            }
            addRemaining(iter);
        }
        return tokens.toArray(Util.EMPTY_STRING_ARRAY);
    }

    private void processFlattenToken(final Options options, final String token, final boolean stopAtNonOption) throws ParseException {
        if (OptionFormatter.DEFAULT_OPT_PREFIX.equals(token) || OptionFormatter.DEFAULT_LONG_OPT_PREFIX.equals(token)) {
            tokens.add(token);
        } else if (token.startsWith(OptionFormatter.DEFAULT_LONG_OPT_PREFIX)) {
            flattenLongOptionToken(options, token, stopAtNonOption);
        } else if (token.startsWith(OptionFormatter.DEFAULT_OPT_PREFIX)) {
            flattenShortOptionToken(options, token, stopAtNonOption);
        } else {
            processNonOptionToken(token, stopAtNonOption);
        }
    }

    private void flattenLongOptionToken(final Options options, final String token, final boolean stopAtNonOption) throws ParseException {
        final int pos = DefaultParser.indexOfEqual(token);
        final String opt = pos == -1 ? token : token.substring(0, pos);
        final List<String> matchingOpts = options.getMatchingOptions(opt);
        if (matchingOpts.isEmpty()) {
            processNonOptionToken(token, stopAtNonOption);
        } else if (matchingOpts.size() > 1) {
            throw new AmbiguousOptionException(opt, matchingOpts);
        } else {
            currentOption = options.getOption(matchingOpts.get(0));
            tokens.add(OptionFormatter.DEFAULT_LONG_OPT_PREFIX + currentOption.getLongOpt());
            if (pos != -1) {
                tokens.add(token.substring(pos + 1));
            }
        }
    }

    private void flattenShortOptionToken(final Options options, final String token, final boolean stopAtNonOption) throws ParseException {
        if (token.length() == 2 || options.hasOption(token)) {
            processOptionToken(token, stopAtNonOption);
        } else if (!options.getMatchingOptions(token).isEmpty()) {
            flattenPartialMatchToken(options, token, stopAtNonOption);
        } else {
            burstToken(token, stopAtNonOption);
        }
    }

    private void flattenPartialMatchToken(final Options options, final String token, final boolean stopAtNonOption) throws ParseException {
        final List<String> matchingOpts = options.getMatchingOptions(token);
        if (matchingOpts.size() > 1) {
            throw new AmbiguousOptionException(token, matchingOpts);
        }
        final Option opt = options.getOption(matchingOpts.get(0));
        processOptionToken(OptionFormatter.DEFAULT_OPT_PREFIX + opt.getLongOpt(), stopAtNonOption);
    }