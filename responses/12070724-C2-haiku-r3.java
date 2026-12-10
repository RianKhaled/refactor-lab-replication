protected String[] flatten(final Options options, final String[] arguments, final boolean stopAtNonOption) throws ParseException {
        init();
        this.options = options;
        // an iterator for the command line tokens
        final Iterator<String> iter = Arrays.asList(arguments).iterator();
        // process each command line token
        while (iter.hasNext()) {
            // get the next command line token
            final String token = iter.next();
            if (token != null) {
                processToken(options, token, stopAtNonOption);
            }
            addRemaining(iter);
        }
        return tokens.toArray(Util.EMPTY_STRING_ARRAY);
    }

    private void processToken(final Options options, final String token, final boolean stopAtNonOption) throws ParseException {
        // single or double hyphen
        if (OptionFormatter.DEFAULT_OPT_PREFIX.equals(token) || OptionFormatter.DEFAULT_LONG_OPT_PREFIX.equals(token)) {
            tokens.add(token);
        } else if (token.startsWith(OptionFormatter.DEFAULT_LONG_OPT_PREFIX)) {
            processLongOptionToken(options, token, stopAtNonOption);
        } else if (token.startsWith(OptionFormatter.DEFAULT_OPT_PREFIX)) {
            processShortOptionToken(options, token, stopAtNonOption);
        } else {
            processNonOptionToken(token, stopAtNonOption);
        }
    }

    private void processLongOptionToken(final Options options, final String token, final boolean stopAtNonOption) throws ParseException {
        // handle long option --foo or --foo=bar
        final int pos = DefaultParser.indexOfEqual(token);
        final String opt = pos == -1 ? token : token.substring(0, pos); // --foo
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

    private void processShortOptionToken(final Options options, final String token, final boolean stopAtNonOption) throws ParseException {
        if (token.length() == 2 || options.hasOption(token)) {
            processOptionToken(token, stopAtNonOption);
            return;
        }
        final List<String> matchingOpts = options.getMatchingOptions(token);
        if (matchingOpts.isEmpty()) {
            // requires bursting
            burstToken(token, stopAtNonOption);
            return;
        }
        if (matchingOpts.size() > 1) {
            throw new AmbiguousOptionException(token, matchingOpts);
        }
        final Option opt = options.getOption(matchingOpts.get(0));
        processOptionToken(OptionFormatter.DEFAULT_OPT_PREFIX + opt.getLongOpt(), stopAtNonOption);
    }