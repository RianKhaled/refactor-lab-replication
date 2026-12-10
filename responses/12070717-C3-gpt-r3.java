public CommandLine parse(final Options options, final String[] arguments, final Properties properties, final boolean stopAtNonOption)
            throws ParseException {
        initializeParse(options);
        final List<String> tokenList = Arrays.asList(flatten(getOptions(), arguments == null ? Util.EMPTY_STRING_ARRAY : arguments, stopAtNonOption));
        final ListIterator<String> iterator = tokenList.listIterator();
        while (iterator.hasNext()) {
            final String token = iterator.next();
            if (token != null && shouldConsumeRemainingArguments(token, iterator, stopAtNonOption)) {
                addRemainingArguments(iterator);
            }
        }
        processProperties(properties);
        checkRequiredOptions();
        return cmd;
    }

    private void initializeParse(final Options options) throws ParseException {
        options.helpOptions().forEach(Option::clearValues);
        for (final OptionGroup optionGroup : options.getOptionGroups()) {
            optionGroup.setSelected(null);
        }
        setOptions(options);
        cmd = CommandLine.builder().get();
    }

    private boolean shouldConsumeRemainingArguments(final String token, final ListIterator<String> iterator, final boolean stopAtNonOption)
            throws ParseException {
        if (OptionFormatter.DEFAULT_LONG_OPT_PREFIX.equals(token)) {
            return true;
        }
        if (OptionFormatter.DEFAULT_OPT_PREFIX.equals(token)) {
            if (!stopAtNonOption) {
                cmd.addArg(token);
            }
            return stopAtNonOption;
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

    private void addRemainingArguments(final ListIterator<String> iterator) {
        iterator.forEachRemaining(token -> {
            if (!OptionFormatter.DEFAULT_LONG_OPT_PREFIX.equals(token)) {
                cmd.addArg(token);
            }
        });
    }