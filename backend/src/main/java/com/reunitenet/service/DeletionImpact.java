package com.reunitenet.service;

import java.util.List;

/**
 * What deleting a dataset changes.
 *
 * @param people        how many people leave the registry
 * @param changedCases  cases that lose candidates, including those in reopenedCases
 * @param reopenedCases cases left without any candidate, so back to Open
 * @param blockingCases confirmed or reunited cases whose match is in the dataset: it cannot be deleted while there are any
 */
public record DeletionImpact(int people, List<String> changedCases, List<String> reopenedCases, List<String> blockingCases) { }
