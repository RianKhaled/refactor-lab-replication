public CommandLine parse(final Options options, final String[] arguments, final Properties properties, final boolean stopAtNonOption)
            throws ParseException {
        resetOptionState(options);
        setOptions(options);
        cmd = CommandLine.builder().get();
        final List<String> tokenList = Arrays.asList(flatten(getOptions(), arguments == null ? Util.EMPTY_STRING_ARRAY : arguments, stopAtNonOption));
        processTokens(tokenList.listIterator(), stopAtNonOption);
        processProperties(properties);
        checkRequiredOptions();
        return cmd;
    }

    private void resetOptionState(final Options options) {
        options.helpOptions().forEach(Option::clearValues);
        for (final OptionGroup optionGroup : options.getOptionGroups()) {
            optionGroup.setSelected(null);
        }
    }

    private void processTokens(final ListIterator<String> iterator, final boolean stopAtNonOption) throws ParseException {
        while (iterator.hasNext()) {
            final String token = iterator.next();
            if (token != null && processToken(token, iterator, stopAtNonOption)) {
                iterator.forEachRemaining(this::addRemainingToken);
            }
        }
    }

    private boolean processToken(final String token, final ListIterator<String> iterator, final boolean stopAtNonOption) throws ParseException {
        if (OptionFormatter.DEFAULT_LONG_OPT_PREFIX.equals(token)) {
            return true;
        }
        if (OptionFormatter.DEFAULT_OPT_PREFIX.equals(token)) {
            if (stopAtNonOption) {
                return true;
            }
            cmd.addArg(token);
            return false;
        }
        if (token.startsWith(OptionFormatter.DEFAULT_OPT_PREFIX)) {
            if (stopAtNonOption && !getOptions().hasOption(token)) {
                cmd.addArg(token);
                return true;
            }
            processOption(token, iterator);
            return false;
        }
        cmd.addArg(token);
        return stopAtNonOption;
    }

    private void addRemainingToken(final String str) {
        if (!OptionFormatter.DEFAULT_LONG_OPT_PREFIX.equals(str)) {
            cmd.addArg(str);
        }
    }