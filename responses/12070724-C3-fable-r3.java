public CommandLine parse(final Options options, final String[] arguments, final Properties properties, final boolean stopAtNonOption)
            throws ParseException {
        clearOptionData(options);
        // initialize members
        setOptions(options);
        cmd = CommandLine.builder().get();
        final List<String> tokenList = Arrays.asList(flatten(getOptions(), arguments == null ? Util.EMPTY_STRING_ARRAY : arguments, stopAtNonOption));
        final ListIterator<String> iterator = tokenList.listIterator();
        // process each flattened token
        while (iterator.hasNext()) {
            final String token = iterator.next();
            if (token != null && processToken(token, iterator, stopAtNonOption)) {
                addRemainingTokens(iterator);
            }
        }
        processProperties(properties);
        checkRequiredOptions();
        return cmd;
    }

    private void clearOptionData(final Options options) {
        // clear out the data in options in case it's been used before (CLI-71)
        options.helpOptions().forEach(Option::clearValues);
        // clear the data from the groups
        for (final OptionGroup optionGroup : options.getOptionGroups()) {
            optionGroup.setSelected(null);
        }
    }

    private boolean processToken(final String token, final ListIterator<String> iterator, final boolean stopAtNonOption) throws ParseException {
        // the value is the double-dash
        if (OptionFormatter.DEFAULT_LONG_OPT_PREFIX.equals(token)) {
            return true;
        }
        if (OptionFormatter.DEFAULT_OPT_PREFIX.equals(token)) {
            // the value is a single dash
            if (stopAtNonOption) {
                return true;
            }
            cmd.addArg(token);
            return false;
        }
        if (token.startsWith(OptionFormatter.DEFAULT_OPT_PREFIX)) {
            // the value is an option
            if (stopAtNonOption && !getOptions().hasOption(token)) {
                cmd.addArg(token);
                return true;
            }
            processOption(token, iterator);
            return false;
        }
        // the value is an argument
        cmd.addArg(token);
        return stopAtNonOption;
    }

    private void addRemainingTokens(final ListIterator<String> iterator) {
        // eat the remaining tokens
        iterator.forEachRemaining(str -> {
            // ensure only one double-dash is added
            if (!OptionFormatter.DEFAULT_LONG_OPT_PREFIX.equals(str)) {
                cmd.addArg(str);
            }
        });
    }