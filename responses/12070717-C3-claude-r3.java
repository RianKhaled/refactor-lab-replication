public CommandLine parse(final Options options, final String[] arguments, final Properties properties, final boolean stopAtNonOption)
            throws ParseException {
        clearOptionData(options);
        setOptions(options);
        cmd = CommandLine.builder().get();
        boolean eatTheRest = false;
        final List<String> tokenList = Arrays.asList(flatten(getOptions(), arguments == null ? Util.EMPTY_STRING_ARRAY : arguments, stopAtNonOption));
        final ListIterator<String> iterator = tokenList.listIterator();
        while (iterator.hasNext()) {
            final String token = iterator.next();
            if (token != null) {
                eatTheRest = processToken(token, iterator, stopAtNonOption, eatTheRest);
                if (eatTheRest) {
                    addRemainingArgs(iterator);
                }
            }
        }
        processProperties(properties);
        checkRequiredOptions();
        return cmd;
    }

    private void clearOptionData(final Options options) {
        options.helpOptions().forEach(Option::clearValues);
        for (final OptionGroup optionGroup : options.getOptionGroups()) {
            optionGroup.setSelected(null);
        }
    }

    private boolean processToken(final String token, final ListIterator<String> iterator, final boolean stopAtNonOption, boolean eatTheRest)
            throws ParseException {
        if (OptionFormatter.DEFAULT_LONG_OPT_PREFIX.equals(token)) {
            eatTheRest = true;
        } else if (OptionFormatter.DEFAULT_OPT_PREFIX.equals(token)) {
            if (stopAtNonOption) {
                eatTheRest = true;
            } else {
                cmd.addArg(token);
            }
        } else if (token.startsWith(OptionFormatter.DEFAULT_OPT_PREFIX)) {
            if (stopAtNonOption && !getOptions().hasOption(token)) {
                eatTheRest = true;
                cmd.addArg(token);
            } else {
                processOption(token, iterator);
            }
        } else {
            cmd.addArg(token);
            if (stopAtNonOption) {
                eatTheRest = true;
            }
        }
        return eatTheRest;
    }

    private void addRemainingArgs(final ListIterator<String> iterator) {
        iterator.forEachRemaining(str -> {
            if (!OptionFormatter.DEFAULT_LONG_OPT_PREFIX.equals(str)) {
                cmd.addArg(str);
            }
        });
    }