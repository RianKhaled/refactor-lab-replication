public CommandLine parse(final Options options, final String[] arguments, final Properties properties, final boolean stopAtNonOption)
            throws ParseException {
        resetOptionState(options);
        setOptions(options);
        cmd = CommandLine.builder().get();
        final List<String> tokenList = Arrays.asList(flatten(getOptions(), arguments == null ? Util.EMPTY_STRING_ARRAY : arguments, stopAtNonOption));
        final ListIterator<String> iterator = tokenList.listIterator();
        while (iterator.hasNext()) {
            final String token = iterator.next();
            if (token != null && handleToken(token, iterator, stopAtNonOption)) {
                addRemainingArgs(iterator);
            }
        }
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

    private boolean handleToken(final String token, final ListIterator<String> iterator, final boolean stopAtNonOption) throws ParseException {
        if (OptionFormatter.DEFAULT_LONG_OPT_PREFIX.equals(token)) {
            return true;
        }
        if (OptionFormatter.DEFAULT_OPT_PREFIX.equals(token)) {
            return handleSingleDash(token, stopAtNonOption);
        }
        if (token.startsWith(OptionFormatter.DEFAULT_OPT_PREFIX)) {
            return handleOptionToken(token, iterator, stopAtNonOption);
        }
        cmd.addArg(token);
        return stopAtNonOption;
    }

    private boolean handleSingleDash(final String token, final boolean stopAtNonOption) {
        if (stopAtNonOption) {
            return true;
        }
        cmd.addArg(token);
        return false;
    }

    private boolean handleOptionToken(final String token, final ListIterator<String> iterator, final boolean stopAtNonOption) throws ParseException {
        if (stopAtNonOption && !getOptions().hasOption(token)) {
            cmd.addArg(token);
            return true;
        }
        processOption(token, iterator);
        return false;
    }

    private void addRemainingArgs(final ListIterator<String> iterator) {
        iterator.forEachRemaining(str -> {
            if (!OptionFormatter.DEFAULT_LONG_OPT_PREFIX.equals(str)) {
                cmd.addArg(str);
            }
        });
    }