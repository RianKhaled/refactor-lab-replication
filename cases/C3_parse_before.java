    public CommandLine parse(final Options options, final String[] arguments, final Properties properties, final boolean stopAtNonOption)
            throws ParseException {
        // clear out the data in options in case it's been used before (CLI-71)
        options.helpOptions().forEach(Option::clearValues);
        // clear the data from the groups
        for (final OptionGroup optionGroup : options.getOptionGroups()) {
            optionGroup.setSelected(null);
        }
        // initialize members
        setOptions(options);
        cmd = CommandLine.builder().get();
        boolean eatTheRest = false;
        final List<String> tokenList = Arrays.asList(flatten(getOptions(), arguments == null ? Util.EMPTY_STRING_ARRAY : arguments, stopAtNonOption));
        final ListIterator<String> iterator = tokenList.listIterator();
        // process each flattened token
        while (iterator.hasNext()) {
            final String token = iterator.next();
            if (token != null) {
                // the value is the double-dash
                if (OptionFormatter.DEFAULT_LONG_OPT_PREFIX.equals(token)) {
                    eatTheRest = true;
                } else if (OptionFormatter.DEFAULT_OPT_PREFIX.equals(token)) {
                    // the value is a single dash
                    if (stopAtNonOption) {
                        eatTheRest = true;
                    } else {
                        cmd.addArg(token);
                    }
                } else if (token.startsWith(OptionFormatter.DEFAULT_OPT_PREFIX)) {
                    // the value is an option
                    if (stopAtNonOption && !getOptions().hasOption(token)) {
                        eatTheRest = true;
                        cmd.addArg(token);
                    } else {
                        processOption(token, iterator);
                    }
                } else {
                    // the value is an argument
                    cmd.addArg(token);
                    if (stopAtNonOption) {
                        eatTheRest = true;
                    }
                }
                // eat the remaining tokens
                if (eatTheRest) {
                    iterator.forEachRemaining(str -> {
                        // ensure only one double-dash is added
                        if (!OptionFormatter.DEFAULT_LONG_OPT_PREFIX.equals(str)) {
                            cmd.addArg(str);
                        }
                    });
                }
            }
        }
        processProperties(properties);
        checkRequiredOptions();
        return cmd;
    }
